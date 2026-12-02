package dev.joyfin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.joyfin.ui.interaction.focusTarget
import dev.joyfin.ui.model.BrowseActions
import dev.joyfin.ui.theme.CinemaStyle
import dev.joyfin.ui.theme.Palette

/** A static light field needs neither a bitmap nor RenderEffect (Android 9+). */
fun Modifier.cinemaBackground(): Modifier = background(CinemaStyle.Background).drawWithCache {
    val light = Brush.radialGradient(
        listOf(CinemaStyle.Accent.copy(alpha = .065f), Color.Transparent),
        Offset(size.width * .7f, size.height * .22f), size.width * .7f,
    )
    onDrawBehind { drawRect(light) }
}

@Composable
fun CinemaHeader(
    title: String,
    actions: BrowseActions,
    modifier: Modifier = Modifier,
    back: Boolean = true,
    active: String? = null,
    backFocusKey: String = "header:back",
    leading: @Composable () -> Unit = {},
    tools: @Composable RowScope.() -> Unit = {},
    titleContent: (@Composable () -> Unit)? = null,
    focusModifier: @Composable (Modifier, String) -> Modifier = { modifier, key -> modifier.focusTarget(key) },
) {
    Row(modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("cinema:header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (back) IconButton("返回", Glyph.Back, actions.back, focusModifier(Modifier, backFocusKey))
        leading()
        Box(Modifier.weight(1f)) {
            if (titleContent != null) titleContent()
            else PageTitle(title)
        }
        tools()
        Row(Modifier.width(356.dp).testTag("header:toolbar"), horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically) {
            CinemaNav("首页", Glyph.Home, actions.home, "header:home", active == "home", focusModifier)
            CinemaNav("追剧", Glyph.Heart, actions.tracking, "header:tracking", active == "tracking", focusModifier)
            CinemaNav("片库", Glyph.Library, { actions.library(null, "媒体库") }, "header:library", active == "library", focusModifier)
            CinemaNav("搜索", Glyph.Search, actions.search, "header:search", active == "search", focusModifier)
            CinemaNav("设置", Glyph.Settings, actions.settings, "header:account", active == "settings", focusModifier)
        }
    }
}

@Composable
private fun CinemaNav(label: String, icon: Glyph, action: () -> Unit, key: String, selected: Boolean,
    focusModifier: @Composable (Modifier, String) -> Modifier) {
    ExpandingToolbarButton(label, icon, action, focusModifier(Modifier, key), selected = selected,
        iconSize = 18.dp, tint = artworkSecondaryColor(), iconTag = "$key:icon", nameTag = "$key:hint",
        artworkContrast = LocalArtworkText.current)
}
