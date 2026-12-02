package dev.joyfin.ui.features.home.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joyfin.ui.components.ArtworkText as Text
import dev.joyfin.browse.HomeRegion
import dev.joyfin.data.Media
import dev.joyfin.ui.components.*
import dev.joyfin.ui.features.home.components.LocalResumeQuickAction
import dev.joyfin.ui.interaction.LocalScreenFocus
import dev.joyfin.ui.interaction.actionVisualFeedback
import dev.joyfin.ui.interaction.focusTarget
import dev.joyfin.ui.model.ArtworkSource
import dev.joyfin.ui.model.BrowseActions
import dev.joyfin.ui.theme.Palette
import kotlinx.coroutines.launch

@Composable
internal fun TvHomeCollection(section: TvHomeSection, images: ArtworkSource, actions: BrowseActions,
    unit: Dp, selectedKey: String?, onSelected: (String) -> Unit, active: Boolean) {
    var previousError by remember(section.key) { mutableStateOf(section.load.error) }
    val error = section.load.error ?: previousError.takeIf { section.load.loading }
    SideEffect { if (!section.load.loading || section.load.error != null) previousError = section.load.error }
    fun retry() {
        when (section.key) {
            "resume" -> actions.retryHome(HomeRegion.RESUME)
            "latest" -> actions.retryHome(HomeRegion.LATEST)
            else -> section.libraryId?.let(actions.retryLibrary) ?: actions.retryHome(HomeRegion.LIBRARIES)
        }
    }
    fun more() {
        when (section.key) {
            "latest" -> actions.allMedia()
            else -> section.libraryId?.let { actions.libraryWorks(it, section.title) }
                ?: actions.library(null, "媒体库")
        }
    }
    @Composable
    fun target(key: String) = Modifier.focusProperties { canFocus = active }.focusTarget(key, active)
    Row(Modifier.offset(y = unit * 170).fillMaxWidth().padding(horizontal = unit * 96)
        .height(unit * 96).testTag("home:section-header:${section.key}"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(unit * 32)) {
        Text(section.title, Modifier.weight(1f, fill = false), color = Palette.Text, fontFamily = FontFamily.SansSerif,
            fontSize = (unit.value * 40).sp, lineHeight = (unit.value * 56).sp,
            fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (section.hasMore)
            TvHomeCollectionAction("查看全部", Glyph.Next, unit, target(section.moreKey), ::more, compact = true)
    }

    if (section.items.isEmpty()) {
        Column(Modifier.offset(y = unit * if (section.load.loading && error == null) 780 else 332).fillMaxWidth()
            .padding(horizontal = unit * 96), verticalArrangement = Arrangement.spacedBy(unit * 24)) {
            when {
                section.key == "layout" -> ActionButton("调整首页栏目", actions.settings,
                    target("home:layout"), primary = true)
                error != null -> {
                    Caption(browseErrorText(error), maxLines = 2)
                    ActionButton("重试", ::retry, target(section.retryKey), Glyph.Refresh,
                        primary = true, loading = section.load.loading)
                }
                section.load.loading -> TvHomeRailSkeleton(unit)
                else -> Caption("暂无内容")
            }
        }
        return
    }

    var lastIndex by rememberSaveable(section.key) { mutableIntStateOf(0) }
    val matchingIndex = section.items.indexOfFirst { section.selectionKey(it) == selectedKey }
    val selectedIndex = matchingIndex.takeIf { it >= 0 } ?: lastIndex.coerceAtMost(section.items.lastIndex)
    val selected = section.items[selectedIndex]
    TvHomeCollectionInformation(selected, unit)
    val restoreSelection = section.key == "resume" && selectedKey != null && matchingIndex < 0
    SideEffect {
        lastIndex = selectedIndex
        if (section.key == "resume" || section.selectionKey(selected) != selectedKey)
            onSelected(section.selectionKey(selected))
    }
    val row = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0))
    val focus = LocalScreenFocus.current
    val scope = rememberCoroutineScope()
    val quickActions = LocalResumeQuickAction.current
    val keys = section.items.map(section::mediaKey) +
        listOfNotNull(section.retryKey.takeIf { error != null })
    // Capture ownership before the removed card is detached and automatic focus search runs.
    val repairResumeFocus = restoreSelection && focus?.target?.invoke()?.startsWith("继续观看:") == true
    LaunchedEffect(selected.id, active) {
        if (active) {
            val restoreFocus = repairResumeFocus
            if (restoreFocus) focus.rememberTarget(section.mediaKey(selected))
            val visible = row.layoutInfo.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
            if (visible == null || visible.offset < row.layoutInfo.viewportStartOffset ||
                visible.offset + visible.size > row.layoutInfo.viewportEndOffset)
                row.animateScrollToItem((selectedIndex - 4).coerceAtLeast(0))
            if (restoreFocus) {
                // The replacement target must attach after a resume item disappears,
                // even when the smaller rail needs no scrolling to reveal it.
                withFrameNanos {}
                focus.requesters[section.mediaKey(selected)]?.requestFocus()
            }
        }
    }
    LazyRow(
        modifier = Modifier.offset(y = unit * 768).fillMaxWidth().height(unit * 258)
            .testTag("rail:${section.key}")
            .onPreviewKeyEvent { event ->
                if (event.key != Key.DirectionLeft && event.key != Key.DirectionRight) false
                else {
                    if (event.type == KeyEventType.KeyDown) {
                        val index = keys.indexOf(focus?.target?.invoke()).takeIf { it >= 0 } ?: selectedIndex
                        val next = (index + if (event.key == Key.DirectionLeft) -1 else 1).coerceIn(0, keys.lastIndex)
                        val key = keys[next]
                        focus?.rememberTarget?.invoke(key)
                        section.items.getOrNull(next)?.let { onSelected(section.selectionKey(it)) }
                        val requester = focus?.requesters?.get(key)
                        requester?.requestFocus()
                        if (requester == null || next >= section.items.size) scope.launch {
                            row.scrollToItem((next - 4).coerceAtLeast(0))
                            withFrameNanos {}
                            if (focus?.target?.invoke() == key) focus.restore()
                        }
                    }
                    true
                }
            },
        state = row,
        contentPadding = PaddingValues(horizontal = unit * 96, vertical = unit * 12),
        horizontalArrangement = Arrangement.spacedBy(unit * 32),
        verticalAlignment = Alignment.Top,
    ) {
        itemsIndexed(section.items, key = { _, item -> section.selectionKey(item) }) { index, item ->
            TvHomeFocusCard(item, images, unit, index == selectedIndex,
                modifier = target(section.mediaKey(item)).onFocusChanged {
                    if (it.isFocused && (!restoreSelection || index == selectedIndex))
                        onSelected(section.selectionKey(item))
                },
                onLongClick = if (section.key == "resume") ({ quickActions(item) }) else null,
                onClick = { actions.open(item) })
        }
        if (error != null) item(section.retryKey) {
            TvHomeCollectionAction("重试", Glyph.Refresh, unit, target(section.retryKey), ::retry,
                loading = section.load.loading)
        }
    }
    if (error != null) Caption(browseErrorText(error), Modifier.offset(x = unit * 96, y = unit * 676)
        .width(unit * 1550), maxLines = 2)
}

@Composable
private fun TvHomeCollectionInformation(item: Media, unit: Dp) {
    Column(Modifier.offset(x = unit * 96, y = unit * 324).width(unit * 844)
        .heightIn(max = unit * 336).testTag("home:collection-information:${item.id}"),
        verticalArrangement = Arrangement.spacedBy(unit * 16)) {
        Text(item.seriesName.ifBlank { item.name }, Modifier.fillMaxWidth().testTag("home:collection-title:${item.id}"),
            color = Palette.Text, fontFamily = FontFamily.SansSerif, fontSize = (unit.value * 54).sp,
            lineHeight = (unit.value * 68).sp, fontWeight = FontWeight.SemiBold,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        val metadata = tvHomeCardMetadata(item)
        if (metadata.isNotBlank()) Text(metadata, Modifier.testTag("home:card-metadata:${item.id}"),
            color = artworkSecondaryColor(), fontFamily = FontFamily.SansSerif,
            fontSize = (unit.value * 23).sp, lineHeight = (unit.value * 32).sp,
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (item.overview.isNotBlank()) Text(item.overview, Modifier.width(unit * 730)
            .testTag("home:collection-overview"), color = artworkSecondaryColor(),
            fontFamily = FontFamily.SansSerif, fontSize = (unit.value * 23).sp,
            lineHeight = (unit.value * 34).sp, fontWeight = FontWeight.Medium,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TvHomeFocusCard(item: Media, images: ArtworkSource, unit: Dp, expanded: Boolean,
    modifier: Modifier, onLongClick: (() -> Unit)?, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(unit * 12)
    Column(modifier.width(unit * 320).height(unit * 234).onFocusChanged { focused = it.isFocused }
        .semantics { selected = expanded }
        .stableAction(true, onLongClick = onLongClick, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(unit * 180).testTag("home:collection-art:${item.id}")
            .actionVisualFeedback(focused = focused, borderOnly = true, shape = shape)) {
            if (item.type == "Episode") TvHomeEpisodeArtwork(item, images, unit, Modifier.fillMaxSize())
            else {
                Artwork(images.thumbnail(item).ifBlank { images.poster(item) }, images, Modifier.fillMaxSize(), item.name)
            }
            if (item.resumeTicks > 0 && item.ticks > 0) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(unit * 5)
                    .background(Color.Black.copy(alpha = .55f))) {
                    Box(Modifier.fillMaxWidth((item.resumeTicks.toFloat() / item.ticks).coerceIn(.02f, 1f))
                        .fillMaxHeight().background(Palette.Text))
                }
            }
        }
        Text(item.seriesName.ifBlank { item.name },
            Modifier.fillMaxWidth().padding(top = unit * 12), color = Palette.Text,
            fontFamily = FontFamily.SansSerif, fontSize = (unit.value * 23).sp,
            lineHeight = (unit.value * 33).sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TvHomeCollectionAction(text: String, glyph: Glyph, unit: Dp, modifier: Modifier,
    onClick: () -> Unit, loading: Boolean = false, compact: Boolean = false) {
    var focused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val color = if (focused) Palette.Text else artworkSecondaryColor()
    val width = if (compact) Modifier.widthIn(min = unit * 96, max = unit * 400) else Modifier.width(unit * 280)
    Box(modifier.then(width).height(unit * 96).onFocusChanged { focused = it.isFocused }.semantics {
        if (loading) {
            stateDescription = "正在加载"
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }
    }.actionVisualFeedback(focused = focused, enabled = !loading, transparent = true,
        shape = RoundedCornerShape(unit * 12), interactionSource = interactionSource)
        .stableAction(!loading, interactionSource, onClick = onClick), contentAlignment = Alignment.Center) {
        Row((if (compact) Modifier else Modifier.fillMaxWidth()).padding(horizontal = unit * if (compact) 20 else 28),
            horizontalArrangement = if (compact) Arrangement.spacedBy(unit * 10) else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(text, if (compact) Modifier.widthIn(max = unit * 260) else Modifier.weight(1f),
                color = color, fontFamily = FontFamily.SansSerif,
                fontSize = (unit.value * if (compact) 25 else 27).sp, fontWeight = FontWeight.Medium, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            if (loading) LoadingSpinner(tint = color)
            else AppIcon(glyph, Modifier.size(unit * 32), color)
        }
    }
}

@Composable
private fun TvHomeRailSkeleton(unit: Dp) {
    SkeletonRegion {
        Row(horizontalArrangement = Arrangement.spacedBy(unit * 32)) {
            repeat(5) { SkeletonBlock(Modifier.size(unit * 320, unit * 180)) }
        }
    }
}
