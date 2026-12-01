package dev.joyfin.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalTextStyle

/** Local text separation on artwork, without tinting or dimming a single background pixel. */
@Composable
internal fun ArtworkTextContent(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val offset = with(density) { .4.dp.toPx() }
    val radius = with(density) { 2.dp.toPx() }
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(
        shadow = Shadow(Color.Black.copy(alpha = .65f), Offset(0f, offset), radius)), content = content)
}
