package com.bacabareng.app.ui.anime

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bacabareng.domain.anime.interactor.AnimeDetail
import bacabareng.domain.anime.interactor.GetAnimeDetail
import bacabareng.domain.anime.model.AnimeWatchProgress
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.TitleNormalizer
import bacabareng.domain.media.repository.MediaRepository
import bacabareng.domain.source.repository.StubSourceRepository
import com.bacabareng.domain.media.interactor.LinkMangaToSeries
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Detail of one anime series (F11, local-only slice): the series with its
 * seasons and episodes read-only, its watch progress, and the titles of
 * the manga linked to it. Episodes are read-only here — marking an episode
 * watched stays on the episode screen, so this screen never duplicates
 * that action.
 *
 * A linked manga whose row is gone is skipped, not fatal: production
 * [MangaRepository.getMangaById] throws NullPointerException for a
 * dangling link (SQLDelight `awaitAsOne()`), and one dead link must not
 * fail the whole detail. Only that specific exception is caught, per id.
 *
 * The link dialog lives here too, because candidate loading needs the
 * loaded detail: the series title to normalize and the already-linked
 * manga to exclude. Candidates are title matches for the user to pick
 * from — never a link by themselves (F18 invariant) — and the link
 * itself is only made by [LinkMangaToSeries] after the user picks a
 * candidate and confirms.
 */
@AssistedInject
class AnimeDetailViewModel(
    @Assisted private val seriesId: Long,
    private val getAnimeDetail: GetAnimeDetail,
    private val mangaRepository: MangaRepository,
    private val mediaRepository: MediaRepository,
    private val stubSourceRepository: StubSourceRepository,
    private val linkMangaToSeries: LinkMangaToSeries,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(seriesId: Long): AnimeDetailViewModel
    }

    private val loaded = MutableStateFlow<Loaded?>(null)

    val state: StateFlow<AnimeDetailScreenState> = loaded.map { loaded ->
        when {
            loaded == null -> AnimeDetailScreenState.Loading
            loaded.detail == null -> AnimeDetailScreenState.NotFound
            else -> AnimeDetailScreenState.Success(
                detail = loaded.detail,
                linkedMangaTitles = loaded.linkedMangaTitles,
            )
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), AnimeDetailScreenState.Loading)

    private val linkDialog = MutableStateFlow<LinkDialogState>(LinkDialogState.Hidden)

    /** Link dialog state, observed by the detail screen. */
    val linkDialogState: StateFlow<LinkDialogState> = linkDialog.asStateFlow()

    private val _events: Channel<AnimeDetailEvent> = Channel()
    val events = _events.receiveAsFlow()

    /** Last loaded candidates, kept so a failed confirm can return to the list. */
    private var loadedCandidates: List<LinkCandidate> = emptyList()

    init {
        refresh()
    }

    fun openLinkDialog() {
        if (linkDialog.value != LinkDialogState.Hidden) return
        linkDialog.value = LinkDialogState.Loading
        viewModelScope.launch {
            val detail = loaded.value?.detail
            val candidates = if (detail == null) {
                emptyList()
            } else {
                val normalized = TitleNormalizer.normalize(detail.episodes.series.remoteTitle)
                if (normalized == null) {
                    emptyList()
                } else {
                    loadCandidates(normalized, detail.linkedManga)
                }
            }
            loadedCandidates = candidates
            linkDialog.value = LinkDialogState.Candidates(candidates)
        }
    }

    fun selectLinkCandidate(candidate: LinkCandidate) {
        if (linkDialog.value is LinkDialogState.Candidates) {
            linkDialog.value = LinkDialogState.Confirm(candidate)
        }
    }

    fun confirmLink() {
        val candidate = (linkDialog.value as? LinkDialogState.Confirm)?.candidate ?: return
        linkDialog.value = LinkDialogState.Linking(candidate)
        viewModelScope.launch {
            try {
                val linked = linkMangaToSeries(candidate.mangaId, MediaKind.ANIME, candidate.provider)
                linkDialog.value = LinkDialogState.Hidden
                if (linked.localId == seriesId) {
                    // The manga belongs to this series: show it in the linked list.
                    refresh()
                } else {
                    // No series matched this manga, so a new one was made from it
                    // (or it already belonged to another series): open that series.
                    _events.send(AnimeDetailEvent.OpenSeries(linked.localId))
                }
            } catch (_: Exception) {
                // The manga was deleted after it was picked, or the write failed:
                // back to the candidate list instead of failing silently.
                linkDialog.value = LinkDialogState.Candidates(loadedCandidates)
                _events.send(AnimeDetailEvent.LinkFailed)
            }
        }
    }

    fun dismissLinkDialog() {
        if (linkDialog.value !is LinkDialogState.Linking) {
            linkDialog.value = LinkDialogState.Hidden
        }
    }

    private suspend fun loadCandidates(
        normalizedTitle: String,
        alreadyLinked: List<MediaId>,
    ): List<LinkCandidate> {
        val linkedIds = alreadyLinked.map { it.localId }.toSet()
        return mediaRepository.findCandidatesByNormalizedTitle(normalizedTitle)
            .filter { it.kind == MediaKind.MANGA && it.localId !in linkedIds }
            .mapNotNull { mediaId ->
                try {
                    val manga = mangaRepository.getMangaById(mediaId.localId)
                    val (sourceName, provider) = linkableSource(manga) ?: return@mapNotNull null
                    LinkCandidate(
                        mangaId = manga.id,
                        title = manga.title,
                        sourceName = sourceName,
                        provider = provider,
                        url = manga.url,
                    )
                } catch (_: NullPointerException) {
                    // The manga was deleted after it was title-matched: skip it.
                    null
                }
            }
    }

    /**
     * Returns (display name, provider) when [manga] comes from a legacy
     * Anoboy/Jucelebrity source, null otherwise. The provider is the
     * lowercase source name — the only two [LinkMangaToSeries] accepts.
     */
    private suspend fun linkableSource(manga: Manga): Pair<String, String>? {
        val stub = stubSourceRepository.getStubSource(manga.source) ?: return null
        val provider = stub.name.lowercase()
        if (provider != "anoboy" && provider != "jucelebrity") return null
        return stub.name to provider
    }

    private fun refresh() {
        viewModelScope.launch {
            loaded.value = try {
                val detail = getAnimeDetail.await(seriesId)
                val titles = detail.linkedManga.mapNotNull { mediaId ->
                    try {
                        val manga = mangaRepository.getMangaById(mediaId.localId)
                        LinkedMangaTitle(id = manga.id, title = manga.title)
                    } catch (_: NullPointerException) {
                        // The manga was deleted after linking: skip this link.
                        null
                    }
                }
                Loaded(detail = detail, linkedMangaTitles = titles)
            } catch (_: NoSuchElementException) {
                // The series was removed while this screen was open.
                Loaded(detail = null, linkedMangaTitles = emptyList())
            }
        }
    }

    private data class Loaded(
        val detail: AnimeDetail?,
        val linkedMangaTitles: List<LinkedMangaTitle>,
    )
}

/** A linked manga, resolved to the title the detail screen shows. */
@Immutable
data class LinkedMangaTitle(
    val id: Long,
    val title: String,
)

/**
 * One manga the user may link to this series: title-matched, from a
 * legacy Anoboy/Jucelebrity source, and not already linked to it.
 */
@Immutable
data class LinkCandidate(
    val mangaId: Long,
    val title: String,
    val sourceName: String,
    val provider: String,
    val url: String,
)

sealed interface LinkDialogState {

    @Immutable
    data object Hidden : LinkDialogState

    @Immutable
    data object Loading : LinkDialogState

    @Immutable
    data class Candidates(val candidates: List<LinkCandidate>) : LinkDialogState

    @Immutable
    data class Confirm(val candidate: LinkCandidate) : LinkDialogState

    @Immutable
    data class Linking(val candidate: LinkCandidate) : LinkDialogState
}

sealed interface AnimeDetailEvent {

    /** Open the series a link resolved to, when it is not this one. */
    data class OpenSeries(val seriesId: Long) : AnimeDetailEvent

    /** A confirmed link failed (the manga was gone, or the write failed). */
    data object LinkFailed : AnimeDetailEvent
}

sealed interface AnimeDetailScreenState {

    @Immutable
    data object Loading : AnimeDetailScreenState

    @Immutable
    data object NotFound : AnimeDetailScreenState

    @Immutable
    data class Success(
        val detail: AnimeDetail,
        val linkedMangaTitles: List<LinkedMangaTitle>,
    ) : AnimeDetailScreenState {

        /** Percent against the provider total, or local counts when the total is unknown. */
        val progressDisplay: AnimeProgressDisplay
            get() = progressDisplay(detail.progress)

        val progress: AnimeWatchProgress
            get() = detail.progress

        val isEmpty: Boolean
            get() = detail.episodes.seasons.all { it.regular.isEmpty() && it.specials.isEmpty() }
    }
}
