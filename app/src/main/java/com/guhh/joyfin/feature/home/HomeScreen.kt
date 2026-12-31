@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.guhh.joyfin.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.guhh.joyfin.R
import com.guhh.joyfin.data.model.Media
import com.guhh.joyfin.ui.components.CinemaButton
import com.guhh.joyfin.ui.components.CinemaMuted
import com.guhh.joyfin.ui.components.ContentColumn
import com.guhh.joyfin.ui.components.ErrorContent
import com.guhh.joyfin.ui.components.HeroArt
import com.guhh.joyfin.ui.components.MediaCard
import com.guhh.joyfin.ui.components.MediaMetadata
import com.guhh.joyfin.ui.focus.restoreFocus
import com.guhh.joyfin.ui.theme.CinemaLayout

@Composable
fun HomeRoute(
    onOpen: (String) -> Unit,
    onPlay: (String) -> Unit,
    topRequest: Int,
    restoreContentFocus: Boolean,
) {
    val viewModel = hiltViewModel<HomeViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val current = state) {
        HomeUiState.Loading ->
            com.guhh.joyfin.ui.components.CinemaLoadingScreen(
                com.guhh.joyfin.ui.components.LoadingLayout.Home
            )
        HomeUiState.Failed ->
            ContentColumn(Modifier.padding(top = CinemaLayout.headerHeight)) {
                ErrorContent(viewModel::retry)
            }
        is HomeUiState.Ready ->
            HomeScreen(current.media, current.feed, onOpen, onPlay, topRequest, restoreContentFocus)
    }
}

@Composable
internal fun HomeScreen(
    media: List<Media>,
    feed: com.guhh.joyfin.data.repository.HomeFeed,
    onOpen: (String) -> Unit,
    onPlay: (String) -> Unit,
    topRequest: Int,
    restoreContentFocus: Boolean,
) {
    var heroId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusId by rememberSaveable { mutableStateOf("play") }
    val featured = media.find { it.id == heroId } ?: media.firstOrNull()
    val scroll = rememberLazyListState()
    var heroFocused by remember { mutableStateOf(false) }
    var handledTop by rememberSaveable { mutableStateOf(topRequest) }
    LaunchedEffect(topRequest, heroFocused) {
        if (heroFocused || topRequest != handledTop) {
            handledTop = topRequest
            scroll.scrollToItem(0)
        }
    }
    if (featured == null) {
        ContentColumn(Modifier.padding(top = CinemaLayout.headerHeight)) {
            Text(stringResource(R.string.empty_library))
        }
        return
    }
    val indicators =
        feed.featured.map { it.id }.let { if (featured.id in it) it else it + featured.id }
    val position = indicators.indexOf(featured.id)
    val restoreId =
        focusId.takeIf {
            it == "play" || it == "detail" || media.any { item -> it.endsWith(":${item.id}") }
        } ?: "play"
    val density = LocalDensity.current
    val safeTop = with(density) { CinemaLayout.headerHeight.toPx() }
    val safeBottom = with(density) { CinemaLayout.verticalInset.toPx() }
    val heroFocusState = androidx.compose.runtime.rememberUpdatedState(heroFocused)
    val bringIntoView =
        remember(safeTop, safeBottom) {
            object : BringIntoViewSpec {
                override fun calculateScrollDistance(
                    offset: Float,
                    size: Float,
                    containerSize: Float,
                ): Float =
                    when {
                        heroFocusState.value -> 0f
                        offset >= safeTop && offset + size <= containerSize - safeBottom -> 0f
                        size > containerSize -> offset.coerceAtMost(0f)
                        offset < safeTop -> offset - safeTop
                        else -> offset + size - containerSize + safeBottom
                    }
            }
        }
    CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoView) {
        LazyColumn(
            Modifier.fillMaxSize().testTag("home-content").semantics {
                stateDescription =
                    "item=${scroll.firstVisibleItemIndex};offset=${scroll.firstVisibleItemScrollOffset}"
            },
            state = scroll,
            contentPadding = PaddingValues(bottom = 36.dp),
        ) {
            item("hero") {
                Box(
                    Modifier.fillMaxWidth()
                        .height(CinemaLayout.homeHeroHeight)
                        .testTag("home-hero")
                        .onFocusChanged { heroFocused = it.hasFocus }
                        .focusGroup()
                ) {
                    HeroArt(featured.image, Modifier.matchParentSize(), spacious = true)
                    Column(
                        Modifier.align(Alignment.TopStart)
                            .padding(start = 48.dp, top = 87.5.dp, end = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        Text(
                            stringResource(R.string.featured),
                            Modifier.height(12.dp),
                            color = CinemaMuted,
                            fontSize = 9.sp,
                            letterSpacing = 3.sp,
                            lineHeight = 12.sp,
                            style =
                                androidx.compose.ui.text.TextStyle(
                                    platformStyle =
                                        androidx.compose.ui.text.PlatformTextStyle(
                                            includeFontPadding = false
                                        )
                                ),
                        )
                        Spacer(Modifier.height(11.dp))
                        Text(
                            featured.title,
                            Modifier.height(47.5.dp)
                                .wrapContentHeight(Alignment.CenterVertically, unbounded = true),
                            fontSize = 44.sp,
                            lineHeight = 48.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            style =
                                androidx.compose.ui.text.TextStyle(
                                    platformStyle =
                                        androidx.compose.ui.text.PlatformTextStyle(
                                            includeFontPadding = false
                                        )
                                ),
                        )
                        Spacer(Modifier.height(6.5.dp))
                        Text(
                            featured.originalTitle.uppercase(),
                            Modifier.height(16.dp),
                            color = CinemaMuted,
                            fontSize = 12.sp,
                            letterSpacing = 3.5.sp,
                            lineHeight = 16.sp,
                            style =
                                androidx.compose.ui.text.TextStyle(
                                    platformStyle =
                                        androidx.compose.ui.text.PlatformTextStyle(
                                            includeFontPadding = false
                                        )
                                ),
                        )
                        Spacer(Modifier.height(15.dp))
                        MediaMetadata(featured)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            featured.tagline,
                            Modifier.width(395.dp),
                            color = CinemaMuted,
                            fontSize = 13.sp,
                            lineHeight = 20.625.sp,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(15.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            run {
                                CinemaButton(
                                    { onPlay(featured.startEpisode?.id ?: featured.id) },
                                    Modifier.restoreFocus(
                                            restoreContentFocus && restoreId == "play"
                                        )
                                        .onFocusChanged {
                                            if (it.isFocused) focusId = "play"
                                        }
                                        .width(88.dp),
                                    primary = true,
                                    padding = PaddingValues(horizontal = 17.dp),
                                ) {
                                    com.guhh.joyfin.ui.components.CinemaIcon(
                                        "play",
                                        Modifier.size(13.dp),
                                    )
                                    Text(
                                        stringResource(R.string.play),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            CinemaButton(
                                { onOpen(featured.id) },
                                Modifier.restoreFocus(restoreContentFocus && restoreId == "detail")
                                    .onFocusChanged { if (it.isFocused) focusId = "detail" },
                            ) {
                                com.guhh.joyfin.ui.components.CinemaIcon("info", Modifier.size(13.dp))
                                Text(stringResource(R.string.detail), fontSize = 12.sp)
                            }
                        }
                    }
                    Row(
                        Modifier.align(Alignment.BottomEnd).padding(end = 48.dp, bottom = 29.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        indicators.indices.forEach { index ->
                            Box(
                                Modifier.size(if (index == position) 14.dp else 3.dp, 3.dp)
                                    .background(
                                        if (index == position) Color.White else Color(0x55FFFFFF),
                                        CircleShape,
                                    )
                            )
                        }
                        Text(
                            "${(position + 1).toString().padStart(2, '0')} / ${indicators.size.toString().padStart(2, '0')}",
                            fontSize = 9.sp,
                            color = CinemaMuted,
                        )
                    }
                }
            }
            val shelves =
                listOf(
                    "继续观看" to feed.resume,
                    "最近添加" to feed.latest,
                    "高分推荐" to feed.rated,
                )
            shelves.forEachIndexed { index, (title, items) ->
                if (items.isNotEmpty())
                    item(title) {
                        Text(
                            title,
                            Modifier.padding(start = 48.dp, top = 2.dp, bottom = 5.dp)
                                .height(21.dp),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        LazyRow(
                            Modifier.focusRestorer(),
                            contentPadding =
                                PaddingValues(
                                    start = 58.dp,
                                    end = 58.dp,
                                    top = 10.5.dp,
                                    bottom = 28.dp,
                                ),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            items(items, key = { it.id }, contentType = { "home-media-card" }) {
                                item ->
                                val id = "$title:${item.id}"
                                MediaCard(
                                    item,
                                    { onOpen(item.id) },
                                    Modifier.width(204.dp)
                                        .restoreFocus(restoreContentFocus && restoreId == id)
                                        .onFocusChanged {
                                            if (it.isFocused) {
                                                focusId = id
                                                heroId = item.id
                                            }
                                        },
                                    watching = index == 0,
                                )
                            }
                        }
                    }
            }
        }
    }
}
