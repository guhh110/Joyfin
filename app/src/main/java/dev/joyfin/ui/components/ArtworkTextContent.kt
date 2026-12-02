package dev.joyfin.ui.components

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import dev.joyfin.ui.theme.Palette

internal val LocalArtworkText = staticCompositionLocalOf { false }
internal val ArtworkSecondaryText = Color(0xFFECECF0)

@Composable
internal fun artworkSecondaryColor(fallback: Color = Palette.Muted): Color =
    if (LocalArtworkText.current) ArtworkSecondaryText else fallback

/** Tight, glyph-only shadow. Never paints a panel, scrim, stroke or blurred artwork. */
@Composable
internal fun ArtworkTextContent(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val offset = with(density) { 1.dp.toPx() }
    val radius = with(density) { 1.5.dp.toPx() }
    CompositionLocalProvider(LocalArtworkText provides true,
        LocalTextStyle provides LocalTextStyle.current.copy(
            shadow = Shadow(Color.Black.copy(alpha = .85f), Offset(0f, offset), radius)), content = content)
}

/** One measured/accessible Text; an extra short shadow uses that same layout underneath. */
@Composable
internal fun ArtworkText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
    shadowEnabled: Boolean = true,
) {
    val active = LocalArtworkText.current && shadowEnabled
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val offset = with(LocalDensity.current) { .5.dp.toPx() }
    val shadow = Shadow(Color.Black, Offset.Zero, offset)
    Text(text, modifier.then(if (active) Modifier.drawBehind {
        layout?.let { drawText(it, color = Color.Black, topLeft = Offset(0f, offset), shadow = shadow) }
    } else Modifier), color = if (active && color == Palette.Muted) ArtworkSecondaryText else color,
        fontSize = fontSize, fontWeight = fontWeight ?: if (active) FontWeight.Medium else null,
        fontFamily = fontFamily, letterSpacing = letterSpacing, textAlign = textAlign, lineHeight = lineHeight,
        overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines,
        onTextLayout = { if (active) layout = it; onTextLayout(it) },
        style = when {
            active -> LocalTextStyle.current.merge(style)
            !shadowEnabled -> style.copy(shadow = Shadow.None)
            else -> style
        })
}
