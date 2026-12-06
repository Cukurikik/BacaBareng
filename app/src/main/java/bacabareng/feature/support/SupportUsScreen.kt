package bacabareng.feature.support

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bacabareng.presentation.components.AppBar
import com.bacabareng.presentation.more.settings.widget.TextPreferenceWidget
import bacabareng.core.navigation.LocalNavigator
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.automirroredrounded.OpenInNew
import bacabareng.icons.simpleicons.Github
import bacabareng.icons.simpleicons.SimpleIcons
import bacabareng.core.common.Constants
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.i18n.stringResource

@Composable
fun SupportUsScreen() {
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(MR.strings.label_support_us),
                navigateUp = navigator::pop,
            )
        },
    ) { paddingValues ->
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(
                remember(paddingValues) {
                    object : PaddingValues {
                        override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp {
                            return paddingValues.calculateLeftPadding(layoutDirection) +
                                MaterialTheme.padding.medium
                        }

                        override fun calculateTopPadding(): Dp {
                            return 0.dp
                        }

                        override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp {
                            return paddingValues.calculateRightPadding(layoutDirection) +
                                MaterialTheme.padding.medium
                        }

                        override fun calculateBottomPadding(): Dp {
                            return 0.dp
                        }
                    }
                },
            ),
        ) {
            Spacer(modifier = Modifier.height(paddingValues.calculateTopPadding()))

            Text(
                text = stringResource(MR.strings.supportUsScreen_perks),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
            )

            SupportItem(
                icon = SimpleIcons.Github,
                title = stringResource(MR.strings.supportUsScreen_githubRepository),
                onClick = { uriHandler.openUri(Constants.URL_GITHUB_REPO) },
            )
            SupportItem(
                icon = MaterialSymbols.AutoMirroredRounded.OpenInNew,
                title = stringResource(MR.strings.supportUsScreen_githubIssues),
                onClick = { uriHandler.openUri(Constants.URL_GITHUB_ISSUES) },
            )

            Spacer(modifier = Modifier.height(paddingValues.calculateBottomPadding()))
        }
    }
}

@Composable
private fun SupportItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Card {
        TextPreferenceWidget(
            title = title,
            icon = icon,
            widget = {
                Icon(
                    imageVector = MaterialSymbols.AutoMirroredRounded.OpenInNew,
                    contentDescription = null,
                )
            },
            onPreferenceClick = onClick,
        )
    }
}
