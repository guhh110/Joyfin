package dev.joyfin.ui.features.detail.tv

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.joyfin.browse.DetailUiState
import dev.joyfin.ui.components.*
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.interaction.*
import dev.joyfin.ui.model.ArtworkSource
import dev.joyfin.ui.model.BrowseActions
import kotlinx.coroutines.flow.first

/** Movies use the same full-viewport stages and focus handoff as series. */
@Composable
internal fun TvMovieDetailLayout(
    ui: DetailUiState,
    actions: BrowseActions,
    images: ArtworkSource,
    modifier: Modifier = Modifier,
    interactionBlocked: Boolean = false,
    onInformation: () -> Unit,
) {
    val screen = LocalScreenFocus.current
    var focused by rememberSaveable(ui.visit) { mutableStateOf(screen?.target?.invoke() ?: "detail:play") }
    val focus = remember(ui.visit) { DetailFocusCoordinator({ focused }) { focused = it } }
    val peopleList = key(ui.visit) { rememberLazyListState() }
    val relatedList = key(ui.visit) { rememberLazyListState() }
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val media = ui.item
    val sections = tvMovieSections(ui)
    val keys = buildList {
        addAll(listOf("header:back", "header:home", "header:tracking", "header:library", "header:search", "header:account",
            "detail:play", "favorite"))
        if ((media?.resumeTicks ?: 0L) > 0L) add("detail:play-again")
        if (!media?.sources.isNullOrEmpty()) add("header:media-info")
        if (ui.error != null || ui.busy) add("detail:retry")
        addAll(media?.people.orEmpty().map(::moviePersonFocusKey))
        if ("people" in sections && media?.people.isNullOrEmpty()) add("movie:empty:people")
        addAll(ui.related.map { "movie:related:${it.id}" })
        if (ui.relatedLoad.error != null || ui.relatedLoad.loading) add("movie:related:retry")
        if ("related" in sections && ui.related.isEmpty() && ui.relatedLoad.error == null) add("movie:empty:related")
    }
    LaunchedEffect(interactionBlocked, windowFocused) {
        if (!interactionBlocked && windowFocused) focus.move(focused)
    }
    LaunchedEffect(focus.pending, focus.reveal, keys, interactionBlocked, windowFocused) {
        if (interactionBlocked || !windowFocused || focus.reveal == null) return@LaunchedEffect
        val requested = focus.pending ?: return@LaunchedEffect
        val target = requested.takeIf { it in keys } ?: tvMovieEntryTarget(ui,
            tvMovieSectionForTarget(requested)?.takeIf { it in sections } ?: sections.last())
        focus.reveal?.invoke(target)
        val person = media?.people.orEmpty().indexOfFirst { moviePersonFocusKey(it) == target }
        if (person >= 0 && peopleList.layoutInfo.visibleItemsInfo.none { it.index == person }) peopleList.scrollToItem(person)
        val related = ui.related.indexOfFirst { "movie:related:${it.id}" == target }
        if (related >= 0 && relatedList.layoutInfo.visibleItemsInfo.none { it.index == related }) relatedList.scrollToItem(related)
        val requester = snapshotFlow { focus.attached[target] ?: screen?.requesters?.get(target) }.first { it != null }
        withFrameNanos {}
        if (windowFocused && focus.pending == requested && requester?.requestFocus() == true) focus.focused(target)
    }
    var previousKeys by remember { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(keys, interactionBlocked) {
        if (!interactionBlocked && focused in previousKeys && focused !in keys) focus.move(focused)
        previousKeys = keys
    }
    HeroBackdrop(media, images, 0.dp, modifier.fillMaxSize().testTag("movie-detail")) {
        Box(Modifier.fillMaxSize().testTag("detail:hero")) {
            TvDetailPager(ui.visit, sections, focus, ::tvMovieSectionForTarget,
                { tvMovieEntryTarget(ui, it) }, "movie", interactionBlocked,
                mergeExtras = ui.relatedLoad.error == null,
                verticalTarget = { key, target, _ ->
                    when {
                        key == Key.DirectionDown && target == "header:media-info" -> "detail:play"
                        key == Key.DirectionUp && target in listOf("detail:play", "detail:play-again", "favorite") &&
                            !media?.sources.isNullOrEmpty() -> "header:media-info"
                        else -> null
                    }
                }) { section ->
                val gutter = LocalDeviceLayout.current.gutter
                val relatedWidth = minOf(164.dp, ((maxHeight - 100.dp * LocalDensity.current.fontScale) / 1.5f).coerceAtLeast(96.dp))
                val people: @Composable (Boolean) -> Unit = { compact ->
                    if (ui.busy && !ui.ready && media?.people.isNullOrEmpty()) PeopleRailSkeleton(compact)
                    else PeopleRail(media?.people.orEmpty(), images, actions.openPerson, peopleList, compact) {
                        Modifier.detailFocus(moviePersonFocusKey(it), focus)
                    }
                    if (media?.people.isNullOrEmpty()) MovieEmptyFocus("people", focus)
                }
                val related: @Composable (Dp) -> Unit = { width ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (ui.related.isNotEmpty()) {
                            MediaRail("相似作品", ui.related, images, actions.open, focusPrefix = "movie:related",
                                state = relatedList, cardWidth = width) { Modifier.detailFocus("movie:related:${it.id}", focus) }
                        } else {
                            SectionTitle("相似作品", Modifier.padding(horizontal = gutter))
                            if (ui.relatedLoad.loading) RailSkeleton(false, cardWidth = width)
                            else if (ui.relatedLoad.error == null) Caption("暂无内容", Modifier.padding(horizontal = gutter))
                            if (ui.relatedLoad.error == null) MovieEmptyFocus("related", focus)
                        }
                        RegionLoadFeedback(ui.relatedLoad.loading, ui.relatedLoad.error, actions.retryRelated, ui.related.isNotEmpty(),
                            Modifier.padding(horizontal = gutter), reserveSpace = false,
                            retryModifier = Modifier.detailFocus("movie:related:retry", focus))
                    }
                }
                when (section) {
                    "introduction" -> Column(Modifier.fillMaxSize().padding(horizontal = gutter)) {
                        Row(Modifier.fillMaxWidth().testTag("movie:toolbar"), horizontalArrangement = Arrangement.End) {
                            if (!media?.sources.isNullOrEmpty()) IconButton("版本信息", Glyph.Info, onInformation,
                                Modifier.detailFocus("header:media-info", focus))
                        }
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            val available = maxHeight / LocalDensity.current.fontScale
                            Column(Modifier.fillMaxWidth(.48f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TvMovieIntroduction(ui, images, available)
                                if (ui.error != null) RegionLoadFeedback(ui.busy, ui.error, actions.retry, ui.ready,
                                    reserveSpace = false, retryModifier = Modifier.detailFocus("detail:retry", focus))
                                TvMovieActions(ui, actions, focus)
                            }
                        }
                    }
                    "people" -> people(false)
                    "related" -> related(relatedWidth)
                    "extras" -> TvDetailExtras(people = { people(true) }, related = related)
                }
            }
        }
    }
}

@Composable
private fun MovieEmptyFocus(section: String, focus: DetailFocusCoordinator) {
    Box(Modifier.fillMaxWidth().height(1.dp).detailFocus("movie:empty:$section", focus)
        .semantics { contentDescription = if (section == "people") "演员与主创加载中" else "相似作品暂无内容" }.focusable())
}

@Composable
private fun TvMovieIntroduction(ui: DetailUiState, images: ArtworkSource, available: Dp) {
    val media = ui.item
    val compact = available < 330.dp
    MediaPill("电影", icon = Glyph.Film)
    if (media?.name.isNullOrBlank()) SkeletonBlock(Modifier.fillMaxWidth(.7f).height(if (compact) 40.dp else 56.dp))
    else MediaTitle(media, images, large = !compact, maxLines = if (compact) 1 else 2,
        logoWidth = 420.dp, logoHeight = if (compact) 40.dp else 88.dp)
    if (media != null) {
        if (!compact && !hasMediaLogo(media, images) && media.originalTitle.isNotBlank() && media.originalTitle != media.name)
            Caption(media.originalTitle, maxLines = 1)
        if (available > 220.dp) MediaMetadata(media)
    }
    if (available > 260.dp) {
        if (ui.busy && media?.overview.isNullOrBlank()) SkeletonText(lines = if (compact) 2 else 3)
        else Caption(media?.overview.orEmpty().ifBlank { "暂无剧情简介" }, maxLines = if (compact) 2 else 3)
    }
}

@Composable
private fun TvMovieActions(ui: DetailUiState, actions: BrowseActions, focus: DetailFocusCoordinator) {
    val media = ui.item
    val isResume = (media?.resumeTicks ?: 0L) > 0L
    val order = listOfNotNull("detail:play", "detail:play-again".takeIf { isResume }, "favorite")
    FlowRow(Modifier.onPreviewKeyEvent { event ->
        if (event.key !in listOf(Key.DirectionLeft, Key.DirectionRight)) false
        else if (focus.pending != null) true
        else {
            val index = order.indexOf(focus.target)
            val next = index + if (event.key == Key.DirectionRight) 1 else -1
            if (event.type == KeyEventType.KeyDown && index >= 0 && next in order.indices) focus.move(order[next])
            true
        }
    }, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionButton(if (isResume) "继续播放" else "播放电影", { media?.let { actions.play(it, false, null) } },
            Modifier.widthIn(min = 144.dp).detailFocus("detail:play", focus), icon = Glyph.Play,
            primary = true, enabled = media != null && ui.ready, loading = ui.busy, maxLines = 1)
        if (isResume) ActionButton("从头播放", { media?.let { actions.play(it, true, null) } },
            Modifier.detailFocus("detail:play-again", focus), icon = Glyph.Refresh,
            enabled = media != null && ui.ready, maxLines = 1)
        ActionButton(if (media?.favorite == true) "已收藏" else "收藏", actions.favorite,
            Modifier.detailFocus("favorite", focus), icon = Glyph.Heart, selected = media?.favorite == true,
            enabled = ui.ready && media != null, loading = ui.favoriteBusy, maxLines = 1)
    }
}
