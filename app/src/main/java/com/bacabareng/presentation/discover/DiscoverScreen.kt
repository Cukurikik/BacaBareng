package com.bacabareng.presentation.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.recommendation.model.DiscoverReason
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.components.material.topSmallPaddingValues
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.EmptyScreen
import bacabareng.presentation.core.util.plus
import com.bacabareng.app.ui.discover.DiscoverScreenState
import com.bacabareng.presentation.components.AppBar
import com.bacabareng.presentation.manga.components.MangaCover

/**
 * Smart Discovery (F01). Every row shows at least one reason — the seed
 * title it shares genres with, or the source it fell back to — never a
 * bare score. The list is local-only: no cover or title here triggers a
 * network request beyond the cover load the library already does.
 */
@Composable
fun DiscoverScreen(
    state: DiscoverScreenState,
    onClickManga: (Manga) -> Unit,
    onSetEnabled: (Boolean) -> Unit,
    navigateUp: () -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.discover),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        when (state) {
            DiscoverScreenState.Loading -> Unit
            DiscoverScreenState.Disabled -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(MaterialTheme.padding.medium),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(MR.strings.discover_disabled),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = { onSetEnabled(true) }) {
                        Text(text = stringResource(MR.strings.discover_turn_on))
                    }
                }
            }
            DiscoverScreenState.Empty -> {
                EmptyScreen(
                    stringRes = MR.strings.discover_empty,
                    modifier = Modifier.padding(paddingValues),
                )
            }
            is DiscoverScreenState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = paddingValues +
                        topSmallPaddingValues +
                        PaddingValues(horizontal = MaterialTheme.padding.medium),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                ) {
                    if (state.fallback) {
                        item(key = "fallback-note") {
                            Text(
                                text = stringResource(MR.strings.discover_fallback_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(
                        items = state.recommendations,
                        key = { recommendation -> recommendation.manga.id },
                        contentType = { "discover_recommendation" },
                    ) { recommendation ->
                        DiscoverRow(
                            manga = recommendation.manga,
                            reasonLines = recommendation.reasons.flatMap { it.toLines() },
                            onClick = { onClickManga(recommendation.manga) },
                        )
                    }
                    item(key = "turn-off") {
                        TextButton(onClick = { onSetEnabled(false) }) {
                            Text(text = stringResource(MR.strings.discover_turn_off))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverRow(
    manga: Manga,
    reasonLines: List<String>,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MangaCover.Square(
            modifier = Modifier.size(56.dp),
            data = manga,
            onClick = onClick,
        )
        Column(
            modifier = Modifier
                .padding(start = MaterialTheme.padding.medium)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = manga.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            reasonLines.forEach { line ->
                Text(
                    text = line,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DiscoverReason.toLines(): List<String> = when (this) {
    is DiscoverReason.GenreMatch -> listOf(
        stringResource(MR.strings.discover_reason_genre, seedTitle),
        stringResource(MR.strings.discover_shared_genres, sharedGenres.joinToString(", ")),
    )
    is DiscoverReason.PopularFallback -> listOf(
        stringResource(MR.strings.discover_reason_popular, sourceName),
    )
}
