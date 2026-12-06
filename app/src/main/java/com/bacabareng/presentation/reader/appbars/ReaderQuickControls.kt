package com.bacabareng.presentation.reader.appbars

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.i18n.stringResource
import kotlin.math.roundToInt

/**
 * Quick reading controls shown above the bottom bar (Stitch
 * `halaman_baca_kontrol_lengkap`): reading direction, brightness and night
 * mode. Every control writes the reader preference it already had in the
 * settings dialog, so nothing here invents behaviour.
 */
@Composable
fun ReaderQuickControls(
    showReadingDirection: Boolean,
    readingDirectionIcon: ImageVector,
    onClickReadingDirection: () -> Unit,
    brightnessValue: Int,
    onBrightnessChange: (Int) -> Unit,
    nightModeEnabled: Boolean,
    onToggleNightMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showBrightnessSlider by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier) {
        AnimatedVisibility(visible = showBrightnessSlider) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MaterialTheme.padding.medium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                Text(
                    text = stringResource(MR.strings.reader_brightness),
                    style = MaterialTheme.typography.bodySmall,
                )
                Slider(
                    value = brightnessValue.toFloat(),
                    onValueChange = { onBrightnessChange(it.roundToInt()) },
                    valueRange = -75f..100f,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = brightnessValue.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showReadingDirection) {
                QuickControlButton(
                    icon = readingDirectionIcon,
                    label = stringResource(MR.strings.reader_reading_direction),
                    selected = false,
                    onClick = onClickReadingDirection,
                )
            }
            QuickControlButton(
                icon = null,
                label = stringResource(MR.strings.reader_brightness),
                selected = showBrightnessSlider,
                onClick = { showBrightnessSlider = !showBrightnessSlider },
            )
            QuickControlButton(
                icon = null,
                label = stringResource(MR.strings.reader_night_mode),
                selected = nightModeEnabled,
                onClick = onToggleNightMode,
            )
        }
    }
}

@Composable
private fun QuickControlButton(
    icon: ImageVector?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}
