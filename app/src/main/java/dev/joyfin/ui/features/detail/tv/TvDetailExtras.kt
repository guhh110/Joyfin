package dev.joyfin.ui.features.detail.tv

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.joyfin.browse.DetailUiState

internal fun tvDetailPages(sections: List<String>, height: Float, fontScale: Float): List<String> =
    if ("people" in sections && "related" in sections && height >= 260f + 200f * fontScale)
        sections.filterNot { it == "related" }.map { if (it == "people") "extras" else it }
    else sections

internal fun showTvDetailRelated(ui: DetailUiState): Boolean = ui.related.isNotEmpty() ||
    ui.relatedLoad.loading || ui.relatedLoad.error != null || !ui.relatedLoad.loaded ||
    ui.item?.people.isNullOrEmpty()

/** The upper cast strip stays compact; the poster row uses the remaining height. */
@Composable
internal fun TvDetailExtras(people: @Composable () -> Unit, related: @Composable (Dp) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        people()
        BoxWithConstraints(Modifier.weight(1f, fill = false).fillMaxWidth()) {
            val textReserve = 50.dp + 70.dp * LocalDensity.current.fontScale
            val width = minOf(164.dp, ((maxHeight - textReserve) / 1.5f + 12.dp).coerceAtLeast(96.dp))
            related(width)
        }
    }
}
