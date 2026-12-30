@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.joyfin.tv.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.joyfin.tv.R
import com.joyfin.tv.data.model.Media
import com.joyfin.tv.ui.components.CinemaButton
import com.joyfin.tv.ui.components.CinemaMuted
import com.joyfin.tv.ui.components.ContentColumn
import com.joyfin.tv.ui.components.ErrorContent
import com.joyfin.tv.ui.components.HeroArt
import com.joyfin.tv.ui.components.MediaCard
import com.joyfin.tv.ui.components.MediaMetadata
import com.joyfin.tv.ui.focus.restoreFocus
import com.joyfin.tv.ui.theme.CinemaLayout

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
            ContentColumn(Modifier.padding(top = CinemaLayout.headerHeight)) {
                Text(stringResource(R.string.loading))
            }
        HomeUiState.Failed ->
            ContentColumn(Modifier.padding(top = CinemaLayout.headerHeight)) {
                ErrorContent(viewModel::retry)
            }
        is HomeUiState.Ready ->
            HomeScreen(current.media, current.feed, onOpen, onPlay, topRequest, restoreContentFocus)
    }
}

@Composable
private fun HomeScreen(
    media: List<Media>,
    feed: com.joyfin.tv.data.repository.HomeFeed,
    onOpen: (String) -> Unit,
    onPlay: (String) -> Unit,
    topRequest: Int,
    restoreContentFocus: Boolean,
) {
    var heroId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusId by rememberSaveable { mutableStateOf("play") }
    val featured = media.find { it.id == heroId } ?: media.firstOrNull()
    val scroll = rememberLazyListState()
    var handledTop by rememberSaveable { mutableStateOf(topRequest) }
    LaunchedEffect(topRequest) {
        if (topRequest != handledTop) {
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
    val bringIntoView = remember {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float,
            ): Float =
                when {
                    offset >= 81f && offset + size <= containerSize - 27f -> 0f
                    size > containerSize -> offset.coerceAtMost(0f)
                    offset < 81f -> offset - 81f
                    else -> offset + size - containerSize + 27f
                }
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoView) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = scroll,
            contentPadding = PaddingValues(bottom = 36.dp),
        ) {
            item("hero") {
                Box(Modifier.fillMaxWidth().height(316.dp)) {
                    HeroArt(featured.image, Modifier.matchParentSize())
                    Column(
                        Modifier.align(Alignment.TopStart)
                            .padding(start = 48.dp, top = 87.5.dp, end = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Text(
                            stringResource(R.string.featured),
                            color = CinemaMuted,
                            fontSize = 10.sp,
                            letterSpacing = 3.sp,
                        )
                        Text(
                            featured.title,
                            fontSize = 44.sp,
                            lineHeight = 48.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            featured.originalTitle.uppercase(),
                            color = CinemaMuted,
                            fontSize = 12.sp,
                            letterSpacing = 3.sp,
                        )
                        MediaMetadata(featured)
                        Text(
                            featured.tagline,
                            Modifier.width(395.dp),
                            color = CinemaMuted,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            run {
                                CinemaButton(
                                    { onPlay(featured.startEpisode?.id ?: featured.id) },
                                    Modifier.restoreFocus(
                                            restoreContentFocus && restoreId == "play"
                                        )
                                        .onFocusChanged {
                                            if (it.isFocused) focusId = "play"
                                        },
                                    primary = true,
                                ) {
                                    Text("▶  " + stringResource(R.string.play), fontSize = 12.sp)
                                }
                            }
                            CinemaButton(
                                { onOpen(featured.id) },
                                Modifier.restoreFocus(restoreContentFocus && restoreId == "detail")
                                    .onFocusChanged { if (it.isFocused) focusId = "detail" },
                            ) {
                                Text(stringResource(R.string.detail), fontSize = 12.sp)
                            }
                        }
                    }
                    Row(
                        Modifier.align(Alignment.BottomEnd).padding(end = 48.dp, bottom = 58.dp),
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
                            Modifier.padding(start = 48.dp, top = 2.dp),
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
                                    bottom = 12.dp,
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
