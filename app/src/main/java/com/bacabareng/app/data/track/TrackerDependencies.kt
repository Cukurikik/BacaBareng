package com.bacabareng.app.data.track

import android.content.Context
import bacabareng.domain.track.interactor.UpsertTrack
import com.bacabareng.app.network.NetworkHelper
import com.bacabareng.domain.track.interactor.AddTracks
import com.bacabareng.domain.track.service.TrackPreferences
import dev.zacsweers.metro.Inject

@Inject
class TrackerDependencies(
    val context: Context,
    val trackPreferences: TrackPreferences,
    val networkHelper: Lazy<NetworkHelper>,
    val addTracks: Lazy<AddTracks>,
    val upsertTrack: Lazy<UpsertTrack>,
)
