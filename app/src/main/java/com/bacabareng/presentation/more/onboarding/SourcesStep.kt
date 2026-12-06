package com.bacabareng.presentation.more.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import bacabareng.app.di.appGraph
import bacabareng.core.common.preference.getAndSet
import bacabareng.domain.source.model.Source
import bacabareng.i18n.MR
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.util.collectAsState
import com.bacabareng.app.source.bundled.BundledSources
import com.bacabareng.presentation.browse.components.BaseSourceItem

internal class SourcesStep : OnboardingStep {

    override val isComplete: Boolean = true

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val sourcePreferences = remember { context.appGraph.sourcePreferences }

        val pinnedSources by sourcePreferences.pinnedSources.collectAsState()
        val enabledWarnings by sourcePreferences.enabledContentWarnings.collectAsState()

        // Same filter AndroidSourceManager applies when it registers the bundled
        // sources, so a source hidden by the content-warning toggle is not offered here.
        val sources = remember(enabledWarnings) {
            BundledSources.all().filter { it.contentWarning in enabledWarnings }
        }

        Column(
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            Text(
                text = stringResource(MR.strings.onboarding_sources_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            Text(
                text = stringResource(MR.strings.onboarding_sources_info),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            sources.forEach { source ->
                val pinned = source.id.toString() in pinnedSources
                // BaseSourceItem takes the domain Source model, not the
                // bundled source implementation, so map it across.
                val domainSource = Source(
                    id = source.id,
                    lang = source.lang,
                    name = source.name,
                    supportsLatest = source.supportsLatest,
                    isStub = false,
                    isBundled = true,
                )
                BaseSourceItem(
                    source = domainSource,
                    onClickItem = {
                        // Pinning only moves the source to the top of Browse;
                        // it never disables another source or changes source logic.
                        sourcePreferences.pinnedSources.getAndSet { pinnedIds ->
                            if (pinned) {
                                pinnedIds.minus(source.id.toString())
                            } else {
                                pinnedIds.plus(source.id.toString())
                            }
                        }
                    },
                    action = { Checkbox(checked = pinned, onCheckedChange = null) },
                )
            }
        }
    }
}
