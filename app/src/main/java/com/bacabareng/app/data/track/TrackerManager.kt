package com.bacabareng.app.data.track

import com.bacabareng.app.data.track.anilist.Anilist
import com.bacabareng.app.data.track.bangumi.Bangumi
import com.bacabareng.app.data.track.comick.Comick
import com.bacabareng.app.data.track.hikka.Hikka
import com.bacabareng.app.data.track.kavita.Kavita
import com.bacabareng.app.data.track.kitsu.Kitsu
import com.bacabareng.app.data.track.komga.Komga
import com.bacabareng.app.data.track.mangabaka.MangaBaka
import com.bacabareng.app.data.track.mangaupdates.MangaUpdates
import com.bacabareng.app.data.track.myanimelist.MyAnimeList
import com.bacabareng.app.data.track.shikimori.Shikimori
import com.bacabareng.app.data.track.suwayomi.Suwayomi
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.combine

@Inject
@SingleIn(AppScope::class)
class TrackerManager(
    val myAnimeList: MyAnimeList,
    val aniList: Anilist,
    val kitsu: Kitsu,
    val shikimori: Shikimori,
    val bangumi: Bangumi,
    val komga: Komga,
    val mangaUpdates: MangaUpdates,
    val kavita: Kavita,
    val suwayomi: Suwayomi,
    val hikka: Hikka,
    val mangaBaka: MangaBaka,
    val comick: Comick,
) {

    val trackers = listOf(
        mangaBaka,
        myAnimeList,
        aniList,
        kitsu,
        shikimori,
        bangumi,
        komga,
        mangaUpdates,
        kavita,
        suwayomi,
        hikka,
        comick,
    )

    fun loggedInTrackers() = trackers.filter { it.isLoggedIn }

    fun loggedInTrackersFlow() = combine(trackers.map { it.isLoggedInFlow }) {
        it.mapIndexedNotNull { index, isLoggedIn ->
            if (isLoggedIn) trackers[index] else null
        }
    }

    fun get(id: Long) = trackers.find { it.id == id }

    fun getAll(ids: Set<Long>) = trackers.filter { it.id in ids }
}
