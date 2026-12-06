package com.bacabareng.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Stitch "Malam Membaca" radii (DESIGN.md in
// stitch_bacabareng_manga_library_0_bi8h.zip): sm 4dp, default 8dp, md 12dp,
// lg 16dp, xl 24dp, full pill. Only extraLarge differs from the Material 3
// Expressive defaults, so only it is overridden here.
internal val BacaBarengShapes = Shapes(
    extraLarge = RoundedCornerShape(24.dp),
)
