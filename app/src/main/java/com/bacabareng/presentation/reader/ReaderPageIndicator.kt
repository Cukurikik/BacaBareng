package com.bacabareng.presentation.reader

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.bacabareng.presentation.theme.BacaBarengPreviewTheme

/**
 * Floating pill shown while the reader menus are hidden (Stitch
 * `halaman_baca_imersif_penuh`): current page over total pages, plus the
 * chapter title when known.
 */
@Composable
fun ReaderPageIndicator(
    currentPage: Int,
    totalPages: Int,
    chapterTitle: String? = null,
    modifier: Modifier = Modifier,
) {
    if (currentPage <= 0 || totalPages <= 0) return

    val text = if (chapterTitle.isNullOrBlank()) {
        "$currentPage / $totalPages"
    } else {
        "$currentPage / $totalPages • $chapterTitle"
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@PreviewLightDark
@Composable
private fun ReaderPageIndicatorPreview() {
    BacaBarengPreviewTheme {
        Surface {
            ReaderPageIndicator(currentPage = 10, totalPages = 69, chapterTitle = "Ch. 188")
        }
    }
}
