package com.guhh.joyfin.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.guhh.joyfin.R
import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.data.model.Media
import com.guhh.joyfin.ui.focus.restoreFocus
import com.guhh.joyfin.ui.theme.CinemaLayout
import com.guhh.joyfin.ui.theme.LocalFocusMotion

val CinemaBackground = Color(0xFF0A0A0C)
val CinemaMuted = Color(0xFFBDBDC5)

@Composable fun libraryName(id: LibraryId): String = id.name

@Composable
fun ContentColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxSize().padding(horizontal = CinemaLayout.horizontalInset, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun ErrorContent(onRetry: () -> Unit, requestFocus: Boolean = true) {
    Text(stringResource(R.string.load_error))
    CinemaButton(onRetry, Modifier.restoreFocus(requestFocus), primary = true) {
        Text(stringResource(R.string.retry))
    }
}

@Composable
fun CinemaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    selected: Boolean = false,
    transparent: Boolean = false,
    pill: Boolean = false,
    fillOnFocus: Boolean = false,
    padding: PaddingValues = PaddingValues(horizontal = 17.dp),
    height: androidx.compose.ui.unit.Dp = 34.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = if (pill) CircleShape else RoundedCornerShape(5.dp)
    val surface =
        when {
            primary -> Color(0xFFF5F5F7)
            selected -> Color(0x247F7F85)
            transparent -> Color.Transparent
            else -> Color(0x16FFFFFF)
        }
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { if (selected) this.selected = true },
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = surface,
                contentColor = if (primary) CinemaBackground else Color.White,
                focusedContainerColor =
                    if (primary || fillOnFocus) Color.White else Color(0x35FFFFFF),
                focusedContentColor = if (primary || fillOnFocus) CinemaBackground else Color.White,
            ),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(1.5.dp, Color.White), 2.5.dp, shape)
            ),
    ) {
        Box(
            Modifier.align(Alignment.Center).heightIn(min = height).padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.5.dp),
                content = content,
            )
        }
    }
}

@Composable
fun PrototypeArt(
    name: String?,
    modifier: Modifier = Modifier,
    description: String? = null,
    alignment: Alignment = Alignment.Center,
) {
    if (!name.isNullOrBlank())
        AsyncImage(
            if (name.startsWith("http")) name else "file:///android_asset/prototype/$name.jpg",
            description,
            modifier,
            contentScale = ContentScale.Crop,
            alignment = alignment,
        )
}

@Composable
fun HeroArt(
    image: String?,
    modifier: Modifier = Modifier,
    detail: Boolean = false,
    spacious: Boolean = false,
) {
    val motion = LocalFocusMotion.current
    Box(modifier.background(CinemaBackground)) {
        Crossfade(
            image,
            Modifier.matchParentSize(),
            tween(if (motion) 650 else 0),
            label = "featured art",
        ) { art ->
            PrototypeArt(
                art,
                Modifier.fillMaxSize(),
                alignment = androidx.compose.ui.BiasAlignment(.4f, if (spacious) -.12f else -.26f),
            )
        }
        Box(
            Modifier.matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(if (spacious) 0xDE0A0A0C else 0xF00A0A0C),
                        .28f to Color(if (spacious) 0x920A0A0C else 0xB00A0A0C),
                        .66f to Color(if (spacious) 0x100A0A0C else 0x180A0A0C),
                        1f to Color(0x080A0A0C),
                    )
                )
        )
        Box(
            Modifier.matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x400A0A0C),
                        .28f to Color.Transparent,
                        .4f to Color.Transparent,
                        .8f to Color(if (spacious) 0x4D0A0A0C else 0x6B0A0A0C),
                        1f to CinemaBackground,
                    )
                )
        )
        if (detail) Box(Modifier.matchParentSize().background(Color(0x5E000000)))
    }
}

@Composable
fun Badge(text: String, light: Boolean = false) {
    Text(
        text,
        color = if (light) CinemaBackground else Color(0xFFF2F2F5),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier =
            Modifier.border(
                    if (light) 0.dp else .5.dp,
                    if (light) Color.Transparent else Color(0x60FFFFFF),
                    RoundedCornerShape(2.5.dp),
                )
                .background(
                    if (light) Color(0xFFE8E8EF) else Color(0x0AF5F5FA),
                    RoundedCornerShape(3.dp),
                )
                .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}

@Composable
fun MediaMetadata(media: Media, detail: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (media.rating > 0)
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CinemaIcon("star", Modifier.size(10.dp))
                Text(
                    "%.1f".format(media.rating),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        if (media.year > 0)
            Text(media.year.toString(), fontSize = 11.sp, lineHeight = 16.5.sp, color = CinemaMuted)
        if (media.kind == "Series" && media.seasonCount > 0)
            Text(
                "${media.seasonCount} 季",
                fontSize = 11.sp,
                lineHeight = 16.5.sp,
                color = CinemaMuted,
            )
        if (media.is4k) Badge("4K", light = true)
        media.quality?.let { Badge(it) }
        if (detail) media.audioDescription?.takeIf { it.isNotBlank() }?.let { Badge(it) }
    }
}

@Composable
fun MediaCard(
    media: Media,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    watching: Boolean = false,
) {
    val episode = media.resumeEpisode
    val season = media.seasons.find { it.id == episode?.seasonId }
    ArtworkCard(
        media.image,
        media.title,
        onClick,
        modifier,
        badge =
            if (watching && episode != null && season != null)
                "S${season.number} E${episode.number}"
            else if (media.is4k) "4K" else null,
        badgeStart = watching,
        progress = if (watching) media.progress / 100f else 0f,
    )
}

@Composable
fun ArtworkCard(
    image: String?,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    badgeStart: Boolean = false,
    progress: Float = 0f,
    caption: String? = null,
    endCaption: String? = null,
    ratio: Float = 16f / 9f,
    selected: Boolean = false,
    playIndicator: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(5.dp)
    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(ratio).semantics { if (selected) this.selected = true },
        shape = CardDefaults.shape(shape),
        interactionSource = interaction,
        scale = CardDefaults.scale(focusedScale = if (LocalFocusMotion.current) 1.08f else 1f),
        border =
            CardDefaults.border(
                focusedBorder = Border(BorderStroke(1.dp, Color.White), shape = shape)
            ),
    ) {
        Box(Modifier.fillMaxSize().background(Color(0xFF18181D))) {
            PrototypeArt(image, Modifier.matchParentSize())
            if (!focused) Box(Modifier.matchParentSize().background(Color(0x1B000000)))
            Box(
                Modifier.matchParentSize()
                    .background(
                        Brush.verticalGradient(.32f to Color.Transparent, 1f to Color(0xD9000000))
                    )
            )
            (if (selected) "✓" else badge)?.let {
                Box(
                    Modifier.align(if (badgeStart) Alignment.TopStart else Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Box(
                        Modifier.background(
                                if (selected) Color.White else Color(0xAA101012),
                                RoundedCornerShape(2.5.dp),
                            )
                            .padding(horizontal = 4.5.dp, vertical = 3.dp)
                    ) {
                        if (it == "✓") CinemaIcon("check", Modifier.size(9.dp))
                        else
                            Text(
                                it,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = .5.sp,
                                lineHeight = 13.sp,
                            )
                    }
                }
            }
            if (focused && playIndicator)
                Box(
                    Modifier.align(Alignment.Center)
                        .size(26.dp)
                        .background(Color(0x68101012), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    CinemaIcon("play", Modifier.size(10.5.dp))
                }
            Column(
                Modifier.align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 11.dp, bottom = 11.5.dp)
            ) {
                Text(
                    title,
                    fontSize = if (caption == null) 14.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White,
                )
                if (caption != null)
                    Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(caption, fontSize = 11.sp, color = Color.White)
                        endCaption?.let { Text(it, fontSize = 11.sp, color = CinemaMuted) }
                    }
            }
            if (progress > 0f)
                Box(
                    Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color(0x45FFFFFF))
                ) {
                    Box(
                        Modifier.fillMaxWidth(progress.coerceIn(0f, 1f))
                            .height(2.dp)
                            .background(Color.White)
                    )
                }
        }
    }
}
