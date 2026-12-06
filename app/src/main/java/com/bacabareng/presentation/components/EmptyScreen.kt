package com.bacabareng.presentation.components

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import bacabareng.i18n.MR
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.automirroredrounded.Help
import bacabareng.icons.materialsymbols.rounded.Refresh
import bacabareng.presentation.core.screens.EmptyScreen
import bacabareng.presentation.core.screens.EmptyScreenAction
import com.bacabareng.presentation.theme.BacaBarengPreviewTheme

@PreviewLightDark
@Composable
private fun NoActionPreview() {
    BacaBarengPreviewTheme {
        Surface {
            EmptyScreen(
                stringRes = MR.strings.empty_screen,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun WithActionPreview() {
    BacaBarengPreviewTheme {
        Surface {
            EmptyScreen(
                stringRes = MR.strings.empty_screen,
                actions = listOf(
                    EmptyScreenAction(
                        stringRes = MR.strings.action_retry,
                        icon = MaterialSymbols.Rounded.Refresh,
                        onClick = {},
                    ),
                    EmptyScreenAction(
                        stringRes = MR.strings.getting_started_guide,
                        icon = MaterialSymbols.AutoMirroredRounded.Help,
                        onClick = {},
                    ),
                ),
            )
        }
    }
}
