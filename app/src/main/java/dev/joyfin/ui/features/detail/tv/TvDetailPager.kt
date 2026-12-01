package dev.joyfin.ui.features.detail.tv

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.joyfin.ui.features.home.tv.TvHomePositions
import dev.joyfin.ui.interaction.*
import dev.joyfin.ui.theme.rememberMotionSpec

/** A shared TV detail paging and focus handoff for movies and series. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TvDetailPager(
    visit: Long,
    sections: List<String>,
    focus: DetailFocusCoordinator,
    sectionForTarget: (String) -> String?,
    entryTarget: (String) -> String,
    tagPrefix: String,
    interactionBlocked: Boolean,
    mergeExtras: Boolean = true,
    rememberSelection: (String) -> Boolean = { true },
    verticalTarget: (Key, String, Map<String, String>) -> String? = { _, _, _ -> null },
    content: @Composable BoxWithConstraintsScope.(String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pages = if (mergeExtras) tvDetailPages(sections, maxHeight.value, LocalDensity.current.fontScale) else sections
        val merged = "extras" in pages
        TvDetailPagerContent(visit, pages, focus,
            sectionForTarget = { target -> sectionForTarget(target)?.let {
                if (merged && it in listOf("people", "related")) "extras" else it
            } },
            entryTarget = { entryTarget(if (it == "extras") "people" else it) },
            tagPrefix, interactionBlocked, rememberSelection,
            verticalTarget = { key, target, selections ->
                val group = sectionForTarget(target)
                when {
                    merged && key == Key.DirectionDown && group == "people" -> selections["related"] ?: entryTarget("related")
                    merged && key == Key.DirectionUp && group == "related" -> selections["people"] ?: entryTarget("people")
                    else -> verticalTarget(key, target, selections)
                }
            }, selectionGroup = sectionForTarget, content = content)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvDetailPagerContent(
    visit: Long,
    sections: List<String>,
    focus: DetailFocusCoordinator,
    sectionForTarget: (String) -> String?,
    entryTarget: (String) -> String,
    tagPrefix: String,
    interactionBlocked: Boolean,
    rememberSelection: (String) -> Boolean,
    verticalTarget: (Key, String, Map<String, String>) -> String?,
    selectionGroup: (String) -> String?,
    content: @Composable BoxWithConstraintsScope.(String) -> Unit,
) {
    val platformScroll = LocalBringIntoViewSpec.current
    val latestSections by rememberUpdatedState(sections)
    val latestSectionForTarget by rememberUpdatedState(sectionForTarget)
    val latestEntryTarget by rememberUpdatedState(entryTarget)
    var activeKey by rememberSaveable(visit) { mutableStateOf("introduction") }
    var selections by rememberSaveable(visit) { mutableStateOf(hashMapOf<String, String>()) }
    val pager = rememberPagerState(initialPage = sections.indexOf(activeKey).coerceAtLeast(0),
        pageCount = { latestSections.size })
    val animation = rememberMotionSpec<Float>(240)
    var transferSource by remember { mutableStateOf<String?>(null) }
    val screen = LocalScreenFocus.current
    val pageScroll = remember { object : BringIntoViewSpec {
        override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) = 0f
    } }
    fun entry(section: String) = selections[section] ?: latestEntryTarget(section)
    val latestEntry by rememberUpdatedState<(String) -> String>(::entry)
    val reveal: suspend (String) -> Unit = remember(pager, focus, animation) { { target ->
        val destination = latestSectionForTarget(target)?.let { latestSections.indexOf(it) } ?: -1
        if (destination >= 0 && (pager.settledPage != destination || pager.currentPageOffsetFraction != 0f)) {
            transferSource = latestSections.getOrNull(pager.settledPage)
            pager.animateScrollToPage(destination, animationSpec = animation)
            activeKey = latestSections[destination]
            withFrameNanos {}
        }
    } }
    val enter: () -> Unit = remember(focus, pager) { {
        focus.move(latestEntry(latestSections[pager.settledPage.coerceAtMost(latestSections.lastIndex)]))
    } }
    DisposableEffect(focus, screen, reveal, enter) {
        focus.reveal = reveal
        screen?.contentEntry = enter
        onDispose {
            if (focus.reveal === reveal) focus.reveal = null
            if (screen?.contentEntry === enter) screen.contentEntry = null
        }
    }
    LaunchedEffect(focus.target, focus.pending) {
        val target = focus.target
        val section = sectionForTarget(target)
        if (focus.pending == null) {
            transferSource = null
            if (section != null && rememberSelection(target))
                selections = HashMap(selections).apply {
                    put(section, target)
                    selectionGroup(target)?.let { put(it, target) }
                }
        }
    }
    // Capture before the old page is detached: native focus search can otherwise save
    // a neighbouring control while merged/split pages are being replaced.
    val targetBeforeStructureChange = focus.target
    LaunchedEffect(sections) {
        val index = sections.indexOf(sectionForTarget(targetBeforeStructureChange)).takeIf { activeKey !in sections && it >= 0 }
            ?: sections.indexOf(activeKey).takeIf { it >= 0 }
            ?: pager.currentPage.coerceAtMost(sections.lastIndex)
        if (activeKey !in sections) {
            activeKey = sections[index]
            if (!targetBeforeStructureChange.startsWith("header:") && sectionForTarget(targetBeforeStructureChange) != activeKey)
                focus.move(entry(activeKey))
            else if (!targetBeforeStructureChange.startsWith("header:")) focus.move(targetBeforeStructureChange)
        }
        if (pager.currentPage != index) pager.scrollToPage(index)
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = minOf(maxWidth / 1920, maxHeight / 1080)
        CompositionLocalProvider(LocalBringIntoViewSpec provides pageScroll) {
            VerticalPager(pager, key = { latestSections[it] }, userScrollEnabled = false,
                // Do not detach the old focused page until destination focus is acquired.
                beyondViewportPageCount = if (transferSource != null) sections.lastIndex else 1,
                modifier = Modifier.fillMaxSize().testTag("detail:scroll").onPreviewKeyEvent { event ->
                    if (interactionBlocked) return@onPreviewKeyEvent false
                    if (event.key !in listOf(Key.DirectionUp, Key.DirectionDown, Key.PageUp, Key.PageDown))
                        return@onPreviewKeyEvent false
                    if (focus.pending != null || pager.isScrollInProgress) return@onPreviewKeyEvent true
                    if (event.type == KeyEventType.KeyDown) {
                        val index = pager.settledPage
                        val explicit = verticalTarget(event.key, focus.target, selections)
                        when {
                            explicit != null -> focus.move(explicit)
                            event.key == Key.DirectionUp && index == 0 -> focus.move("header:back")
                            else -> {
                                val next = (index + if (event.key == Key.DirectionDown || event.key == Key.PageDown) 1 else -1)
                                    .coerceIn(0, latestSections.lastIndex)
                                if (next != index) focus.move(entry(latestSections[next]))
                            }
                        }
                    }
                    true
                }) { index ->
                val section = latestSections[index]
                val active = index == pager.settledPage || section == transferSource
                CompositionLocalProvider(LocalDetailFocusEnabled provides (active && !interactionBlocked),
                    LocalBringIntoViewSpec provides platformScroll) {
                    BoxWithConstraints(Modifier.fillMaxSize().testTag("$tagPrefix:section:$section")
                        .padding(top = 84.dp, bottom = 24.dp), contentAlignment = Alignment.CenterStart) {
                        content(section)
                    }
                }
            }
        }
        TvHomePositions(pager.settledPage, sections.size, unit,
            Modifier.align(Alignment.CenterEnd).padding(end = unit * 32).testTag("$tagPrefix:positions"))
    }
}
