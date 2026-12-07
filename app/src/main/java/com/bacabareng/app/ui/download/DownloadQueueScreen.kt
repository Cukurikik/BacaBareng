package com.bacabareng.app.ui.download

import android.text.format.Formatter
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.LocalNavigator
import bacabareng.i18n.MR
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.automirroredrounded.Sort
import bacabareng.icons.materialsymbols.roundedfilled.Pause
import bacabareng.icons.materialsymbols.roundedfilled.PlayArrow
import bacabareng.presentation.core.components.Pill
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.EmptyScreen
import com.bacabareng.app.data.download.DownloadEstimate
import com.bacabareng.presentation.components.AppBar
import com.bacabareng.presentation.components.AppBarActions
import com.bacabareng.presentation.components.DropdownMenu
import com.bacabareng.presentation.components.NestedMenuItem
import com.bacabareng.presentation.download.DownloadQueueList
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun DownloadQueueScreen() {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<DownloadQueueViewModel>()
    val downloadList by viewModel.state.collectAsStateWithLifecycle()
    val downloadCount by remember {
        derivedStateOf { downloadList.sumOf { it.downloads.size } }
    }
    val estimate by viewModel.estimate.collectAsStateWithLifecycle()

    LaunchedEffect(downloadList) {
        viewModel.refreshEstimate()
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    var fabExpanded by remember { mutableStateOf(true) }
    val nestedScrollConnection = remember {
        // All this lines just for fab state :/
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                fabExpanded = available.y >= 0
                return scrollBehavior.nestedScrollConnection.onPreScroll(available, source)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                return scrollBehavior.nestedScrollConnection.onPostScroll(consumed, available, source)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                return scrollBehavior.nestedScrollConnection.onPreFling(available)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return scrollBehavior.nestedScrollConnection.onPostFling(consumed, available)
            }
        }
    }

    Scaffold(
        topBar = {
            AppBar(
                titleContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(MR.strings.label_download_queue),
                            maxLines = 1,
                            modifier = Modifier.weight(1f, false),
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (downloadCount > 0) {
                            val pillAlpha = if (isSystemInDarkTheme()) 0.12f else 0.08f
                            Pill(
                                text = "$downloadCount",
                                modifier = Modifier.padding(start = 4.dp),
                                color = MaterialTheme.colorScheme.onBackground
                                    .copy(alpha = pillAlpha),
                                fontSize = 14.sp,
                            )
                        }
                    }
                },
                navigateUp = navigator::pop,
                actions = {
                    if (downloadList.isNotEmpty()) {
                        var sortExpanded by remember { mutableStateOf(false) }
                        val onDismissRequest = { sortExpanded = false }
                        DropdownMenu(
                            expanded = sortExpanded,
                            onDismissRequest = onDismissRequest,
                        ) {
                            NestedMenuItem(
                                text = { Text(text = stringResource(MR.strings.action_order_by_upload_date)) },
                                children = { closeMenu ->
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(MR.strings.action_newest)) },
                                        onClick = {
                                            viewModel.reorderQueue(
                                                { it.chapter.dateUpload },
                                                true,
                                            )
                                            closeMenu()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(MR.strings.action_oldest)) },
                                        onClick = {
                                            viewModel.reorderQueue(
                                                { it.chapter.dateUpload },
                                                false,
                                            )
                                            closeMenu()
                                        },
                                    )
                                },
                            )
                            NestedMenuItem(
                                text = { Text(text = stringResource(MR.strings.action_order_by_chapter_number)) },
                                children = { closeMenu ->
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(MR.strings.action_asc)) },
                                        onClick = {
                                            viewModel.reorderQueue(
                                                { it.chapter.chapterNumber },
                                                false,
                                            )
                                            closeMenu()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(text = stringResource(MR.strings.action_desc)) },
                                        onClick = {
                                            viewModel.reorderQueue(
                                                { it.chapter.chapterNumber },
                                                true,
                                            )
                                            closeMenu()
                                        },
                                    )
                                },
                            )
                        }

                        AppBarActions(
                            listOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_sort),
                                    icon = MaterialSymbols.AutoMirroredRounded.Sort,
                                    onClick = { sortExpanded = true },
                                ),
                                AppBar.OverflowAction(
                                    title = stringResource(MR.strings.action_cancel_all),
                                    onClick = { viewModel.clearQueue() },
                                ),
                            ),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            val isRunning by viewModel.isDownloaderRunning.collectAsStateWithLifecycle()
            SmallExtendedFloatingActionButton(
                text = {
                    val id = if (isRunning) {
                        MR.strings.action_pause
                    } else {
                        MR.strings.action_resume
                    }
                    Text(text = stringResource(id))
                },
                icon = {
                    val icon = if (isRunning) {
                        MaterialSymbols.RoundedFilled.Pause
                    } else {
                        MaterialSymbols.RoundedFilled.PlayArrow
                    }
                    Icon(imageVector = icon, contentDescription = null)
                },
                onClick = {
                    if (isRunning) {
                        viewModel.pauseDownloads()
                    } else {
                        viewModel.startDownloads()
                    }
                },
                expanded = fabExpanded,
                modifier = Modifier.animateFloatingActionButton(
                    visible = downloadList.isNotEmpty(),
                    alignment = Alignment.BottomEnd,
                ),
            )
        },
    ) { contentPadding ->
        if (downloadList.isEmpty()) {
            EmptyScreen(
                stringRes = MR.strings.information_no_downloads,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }

        Column(modifier = Modifier.padding(contentPadding)) {
            estimate?.let { DownloadEstimateBanner(it) }

            DownloadQueueList(
                sections = downloadList,
                lazyListState = rememberLazyListState(),
                contentPadding = PaddingValues(0.dp),
                onReorder = viewModel::reorder,
                onMove = viewModel::move,
                onMoveSeries = viewModel::moveSeries,
                onCancel = { viewModel.cancel(listOf(it)) },
                onCancelSeries = viewModel::cancelSeries,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(nestedScrollConnection),
            )
        }
    }
}

@Composable
private fun DownloadEstimateBanner(estimate: DownloadEstimate) {
    val context = LocalContext.current
    val freeText = estimate.freeBytes?.let { Formatter.formatFileSize(context, it) }
        ?: stringResource(MR.strings.download_estimate_free_unknown)
    val text = when {
        estimate.fits == false && estimate.estimatedBytes != null -> stringResource(
            MR.strings.download_estimate_no_space,
            Formatter.formatFileSize(context, estimate.estimatedBytes),
            freeText,
        )
        estimate.estimatedBytes != null && estimate.unknownChapterCount == 0 -> stringResource(
            MR.strings.download_estimate_known,
            Formatter.formatFileSize(context, estimate.estimatedBytes),
            estimate.chapterCount,
            freeText,
        )
        estimate.estimatedBytes != null -> stringResource(
            MR.strings.download_estimate_partial,
            Formatter.formatFileSize(context, estimate.estimatedBytes),
            estimate.unknownChapterCount,
            freeText,
        )
        else -> stringResource(
            MR.strings.download_estimate_unknown,
            estimate.chapterCount,
            freeText,
        )
    }
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = MaterialTheme.padding.small,
                end = MaterialTheme.padding.small,
                top = MaterialTheme.padding.small,
            ),
        color = if (estimate.fits == false) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        style = MaterialTheme.typography.bodySmall,
    )
}
