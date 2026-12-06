package com.bacabareng.presentation.track.components

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.bacabareng.app.data.track.Tracker
import com.bacabareng.test.DummyTracker

internal class TrackLogoIconPreviewProvider : PreviewParameterProvider<Tracker> {

    override val values: Sequence<Tracker>
        get() = sequenceOf(
            DummyTracker(
                id = 1L,
                name = "Dummy Tracker",
            ),
        )
}
