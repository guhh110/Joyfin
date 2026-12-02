package dev.joyfin.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import dev.joyfin.ui.components.ArtworkText as Text
import dev.joyfin.ui.theme.Palette
import dev.joyfin.ui.device.LocalDeviceLayout

@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier) {
    val tv = LocalDeviceLayout.current.television
    Text(text, modifier.semantics { heading() }, color = Palette.Text,
        fontFamily = FontFamily.SansSerif, fontSize = if (tv) 20.sp else 18.sp,
        fontWeight = if (tv) FontWeight.Normal else FontWeight.Medium,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun PanelTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, color = Palette.Text,
        fontFamily = FontFamily.SansSerif, fontSize = 20.sp, fontWeight = FontWeight.Medium,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun Caption(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Palette.Muted,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text,
        modifier,
        color = if (color == Palette.Muted) artworkSecondaryColor(color) else color,
        fontWeight = if (LocalArtworkText.current) FontWeight.Medium else null,
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        color = Palette.Text,
        fontFamily = FontFamily.SansSerif,
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.3).sp,
    )
}

@Composable
fun FilmTitle(
    text: String,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    maxLines: Int = 2,
) {
    Text(
        text,
        modifier,
        color = Palette.Text,
        fontFamily = FontFamily.SansSerif,
        fontSize = if (large) 46.sp else 32.sp,
        lineHeight = if (large) 56.sp else 40.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = if (large) (-1.2).sp else (-0.8).sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}
