package com.bacabareng.app.data.download

import android.content.Context
import androidx.core.content.edit
import bacabareng.domain.chapter.interactor.GetChapter
import bacabareng.domain.manga.interactor.GetManga
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.source.service.SourceManager
import com.bacabareng.app.data.download.model.Download
import com.bacabareng.app.source.online.HttpSource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * This class is used to persist active downloads across application restarts.
 */
@Inject
@SingleIn(AppScope::class)
class DownloadStore(
    context: Context,
    private val sourceManager: SourceManager,
    private val json: Json,
    private val getManga: GetManga,
    private val getChapter: GetChapter,
) {

    /**
     * Preference file where active downloads are stored.
     */
    private val preferences by lazy { context.getSharedPreferences("active_downloads", Context.MODE_PRIVATE) }

    /**
     * Counter used to keep the queue order.
     */
    private var counter = 0

    /**
     * Adds a list of downloads to the store.
     *
     * @param downloads the list of downloads to add.
     */
    fun addAll(downloads: List<Download>) {
        preferences.edit {
            downloads.forEach { putString(getKey(it), serialize(it)) }
        }
    }

    /**
     * Removes a download from the store.
     *
     * @param download the download to remove.
     */
    fun remove(download: Download) {
        // Read outside edit {}: its receiver is the Editor, which has no
        // getStringSet, so the paused set must be read from preferences.
        val paused = preferences.getStringSet(PAUSED_CHAPTER_IDS_KEY, emptySet()).orEmpty()
        preferences.edit {
            remove(getKey(download))
            if (download.chapter.id.toString() in paused) {
                putStringSet(PAUSED_CHAPTER_IDS_KEY, paused - download.chapter.id.toString())
            }
        }
    }

    /**
     * Removes a list of downloads from the store.
     *
     * @param downloads the download to remove.
     */
    fun removeAll(downloads: List<Download>) {
        // Read outside edit {}: its receiver is the Editor, which has no
        // getStringSet, so the paused set must be read from preferences.
        val removedIds = downloads.map { it.chapter.id.toString() }.toSet()
        val paused = preferences.getStringSet(PAUSED_CHAPTER_IDS_KEY, emptySet()).orEmpty()
        preferences.edit {
            downloads.forEach { remove(getKey(it)) }
            // A canceled chapter must not come back paused on restart: its pause is gone with
            // the queue entry, as in remove()
            if (paused.any { it in removedIds }) {
                putStringSet(PAUSED_CHAPTER_IDS_KEY, paused - removedIds)
            }
        }
    }

    /**
     * Removes all the downloads from the store. Paused chapter ids are kept: they describe
     * chapters, not stored downloads, and are pruned when the queue is restored.
     */
    fun clear() {
        val keys = preferences.all.keys.filter { it != PAUSED_CHAPTER_IDS_KEY }
        preferences.edit {
            keys.forEach { remove(it) }
        }
    }

    /**
     * Marks [chapterId] as paused or resumed by the user. Kept in the same preferences file as
     * the queue (not a database table), so a paused download survives an app restart.
     */
    fun setPaused(chapterId: Long, paused: Boolean) {
        setPausedIds(
            getPausedChapterIds().let { if (paused) it + chapterId else it - chapterId },
        )
    }

    fun setPausedIds(chapterIds: Set<Long>) {
        preferences.edit {
            putStringSet(PAUSED_CHAPTER_IDS_KEY, chapterIds.map { it.toString() }.toSet())
        }
    }

    fun getPausedChapterIds(): Set<Long> {
        return preferences.getStringSet(PAUSED_CHAPTER_IDS_KEY, emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()
    }

    fun clearPaused() {
        preferences.edit {
            remove(PAUSED_CHAPTER_IDS_KEY)
        }
    }

    /**
     * Returns the preference's key for the given download.
     *
     * @param download the download.
     */
    private fun getKey(download: Download): String {
        return download.chapter.id.toString()
    }

    /**
     * Returns the list of downloads to restore. It should be called in a background thread.
     */
    suspend fun restore(): List<Download> {
        val objs = preferences.all
            .mapNotNull { it.value as? String }
            .mapNotNull { deserialize(it) }
            .sortedBy { it.order }

        val downloads = mutableListOf<Download>()
        if (objs.isNotEmpty()) {
            val cachedManga = mutableMapOf<Long, Manga?>()
            for ((mangaId, chapterId) in objs) {
                val manga = cachedManga.getOrPut(mangaId) {
                    getManga.await(mangaId)
                } ?: continue
                val source = sourceManager.get(manga.source) as? HttpSource ?: continue
                val chapter = getChapter.await(chapterId) ?: continue
                downloads.add(Download(source, manga, chapter))
            }
        }

        // Clear the store, downloads will be added again immediately.
        clear()
        return downloads
    }

    /**
     * Converts a download to a string.
     *
     * @param download the download to serialize.
     */
    private fun serialize(download: Download): String {
        val obj = DownloadObject(download.manga.id, download.chapter.id, counter++)
        return json.encodeToString(obj)
    }

    /**
     * Restore a download from a string.
     *
     * @param string the download as string.
     */
    private fun deserialize(string: String): DownloadObject? {
        return try {
            json.decodeFromString<DownloadObject>(string)
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        private const val PAUSED_CHAPTER_IDS_KEY = "paused_chapter_ids"
    }
}

/**
 * Class used for download serialization
 *
 * @param mangaId the id of the manga.
 * @param chapterId the id of the chapter.
 * @param order the order of the download in the queue.
 */
@Serializable
private data class DownloadObject(val mangaId: Long, val chapterId: Long, val order: Int)
