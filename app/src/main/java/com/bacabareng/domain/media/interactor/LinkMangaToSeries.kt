package com.bacabareng.domain.media.interactor

import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.drama.repository.DramaRepository
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.repository.MediaRepository
import dev.zacsweers.metro.Inject
import kotlinx.serialization.json.JsonObject
import kotlin.time.Clock

/**
 * Links a legacy Anoboy/Jucelebrity manga row to a new anime_series /
 * drama_show (§7.5, D-06). Offered one-by-one when the entry is opened,
 * with user confirmation — never automatic in the background.
 *
 * The old manga row is NOT deleted and NOT hidden. The new series uses
 * provider `anoboy`/`jucelebrity` with `remote_id` from the manga URL;
 * both sides get an `external_id_mapping` row and a verified `same_work`
 * relation (§3.4). Matching to a metadata provider (Kitsu/TMDB) uses
 * the §3.4 evidence rules and is a separate, user-confirmed step.
 */
@Inject
class LinkMangaToSeries(
    private val mangaRepository: MangaRepository,
    private val animeRepository: AnimeRepository,
    private val dramaRepository: DramaRepository,
    private val mediaRepository: MediaRepository,
) {

    suspend operator fun invoke(mangaId: Long, kind: MediaKind, provider: String): MediaId {
        require(kind == MediaKind.ANIME || kind == MediaKind.DRAMA) {
            "Linking only creates anime_series or drama_show, not $kind"
        }
        require(provider == "anoboy" || provider == "jucelebrity") {
            "Linking is only defined for the anoboy/jucelebrity legacy sources, not $provider"
        }
        val manga = mangaRepository.getMangaById(mangaId)
        val mangaMediaId = MediaId(MediaKind.MANGA, mangaId)
        val now = Clock.System.now()

        // Already linked? Return the existing series instead of duplicating.
        val existingSeriesId = when (kind) {
            MediaKind.ANIME -> animeRepository.getSeriesByProviderRemoteId(provider, manga.url)?.id
            MediaKind.DRAMA -> dramaRepository.getShowByProviderRemoteId(provider, manga.url)?.id
            else -> null
        }
        val seriesId = existingSeriesId ?: when (kind) {
            MediaKind.ANIME -> animeRepository.insertSeries(
                provider = provider,
                remoteId = manga.url,
                remoteTitle = manga.title,
                remoteSynopsis = manga.description,
                remoteStatus = manga.status.toInt(),
                remoteFormat = 0,
                remoteStartDate = null,
                remoteEndDate = null,
                remoteCover = manga.thumbnailUrl,
                remoteBanner = null,
                remoteEpisodeCount = null,
                remoteDurationMin = null,
                remoteStudios = null,
                remoteGenres = manga.genre,
                remoteMemo = JsonObject(emptyMap()),
            )
            MediaKind.DRAMA -> dramaRepository.insertShow(
                provider = provider,
                remoteId = manga.url,
                remoteTitle = manga.title,
                remoteSynopsis = manga.description,
                remoteStatus = manga.status.toInt(),
                remoteCountry = null,
                remoteShowType = null,
                remoteNetwork = null,
                remoteOriginalLanguage = null,
                remoteStartDate = null,
                remoteEndDate = null,
                remoteCover = manga.thumbnailUrl,
                remoteBanner = null,
                remoteEpisodeCount = null,
                remoteDurationMin = null,
                remoteStudios = null,
                remoteGenres = manga.genre,
                remoteMemo = JsonObject(emptyMap()),
            )
            else -> error("unreachable")
        }
        val seriesMediaId = MediaId(kind, seriesId)

        // Both sides map to (provider, manga.url); the link itself is the
        // verified same_work relation (§3.4 rule 2).
        mediaRepository.addExternalId(
            mangaMediaId,
            ExternalId(provider, manga.url, confidence = 1.0, provenance = "user", verifiedAt = now),
        )
        mediaRepository.addExternalId(
            seriesMediaId,
            ExternalId(provider, manga.url, confidence = 1.0, provenance = "user", verifiedAt = now),
        )
        mediaRepository.linkSameWork(mangaMediaId, seriesMediaId)
        return seriesMediaId
    }
}
