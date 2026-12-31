package com.guhh.joyfin.feature.library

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.ui.components.CinemaButton
import com.guhh.joyfin.ui.components.CinemaIcon
import com.guhh.joyfin.ui.components.CinemaMuted
import com.guhh.joyfin.ui.components.ErrorContent
import com.guhh.joyfin.ui.components.MediaCard
import com.guhh.joyfin.ui.components.libraryName
import com.guhh.joyfin.ui.focus.restoreFocus
import com.guhh.joyfin.ui.theme.CinemaLayout

@Composable
fun LibraryRoute(
    libraryId: LibraryId,
    topRequest: Int,
    restoreContentFocus: Boolean,
    onOpen: (String) -> Unit,
) {
    val viewModel =
        hiltViewModel<LibraryViewModel, LibraryViewModel.Factory>(
            creationCallback = { it.create(libraryId) }
        )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LibraryScreen(
        libraryName(libraryId),
        state,
        topRequest,
        restoreContentFocus,
        onOpen,
        viewModel::selectFilter,
        viewModel::toggleSort,
        viewModel::retry,
        viewModel::loadMore,
    )
}

@Composable
internal fun LibraryScreen(
    label: String,
    state: LibraryUiState,
    topRequest: Int,
    restoreContentFocus: Boolean,
    onOpen: (String) -> Unit,
    onFilter: (LibraryFilter) -> Unit,
    onSort: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    var focusId by rememberSaveable { mutableStateOf(LibraryFilter.All.name) }
    val grid = rememberLazyGridState()
    var handledTop by rememberSaveable { mutableStateOf(topRequest) }
    LaunchedEffect(topRequest) {
        if (topRequest != handledTop) {
            handledTop = topRequest
            grid.scrollToItem(0)
        }
    }
    Column(Modifier.fillMaxSize().padding(top = CinemaLayout.headerHeight + 3.dp)) {
        Row(
            Modifier.padding(horizontal = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            state.total?.let {
                Text("${it} 部作品", fontSize = 11.sp, color = CinemaMuted)
            }
        }
        val currentMedia = (state as? LibraryUiState.Ready)?.media.orEmpty()
        val restoreId =
            focusId.takeIf { id ->
                id == "sort" ||
                    LibraryFilter.entries.any { it.name == id } ||
                    currentMedia.any { it.id == id }
            } ?: state.filter.name
        Row(
            Modifier.fillMaxWidth()
                .testTag("library-filters")
                .padding(start = 48.dp, top = 18.dp, end = 48.dp, bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LibraryFilter.entries.forEach { filter ->
                CinemaButton(
                    {
                        focusId = filter.name
                        onFilter(filter)
                        grid.requestScrollToItem(0)
                    },
                    Modifier.restoreFocus(restoreContentFocus && restoreId == filter.name)
                        .onFocusChanged { if (it.isFocused) focusId = filter.name },
                    primary = filter == state.filter,
                    selected = filter == state.filter,
                    pill = true,
                    height = 27.dp,
                    padding = PaddingValues(horizontal = 12.dp, vertical = 6.5.dp),
                ) {
                    if (filter == LibraryFilter.HighRating)
                        CinemaIcon("star", Modifier.size(10.5.dp))
                    Text(filter.label, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            CinemaButton(
                {
                    focusId = "sort"
                    onSort()
                    grid.requestScrollToItem(0)
                },
                Modifier.restoreFocus(restoreContentFocus && restoreId == "sort").onFocusChanged {
                    if (it.isFocused) focusId = "sort"
                },
                pill = true,
                height = 27.dp,
                padding = PaddingValues(horizontal = 12.dp, vertical = 6.5.dp),
            ) {
                CinemaIcon("sort", Modifier.size(10.5.dp))
                Text(
                    if (state.sortByRating) "评分优先" else "最近添加",
                    fontSize = 11.sp,
                )
                CinemaIcon("down", Modifier.size(10.5.dp))
            }
        }
        when (val current = state) {
            is LibraryUiState.Loading ->
                com.guhh.joyfin.ui.components.CinemaLoadingScreen(
                    com.guhh.joyfin.ui.components.LoadingLayout.Library,
                    Modifier.weight(1f),
                )
            is LibraryUiState.Failed ->
                Column(Modifier.padding(48.dp)) { ErrorContent(onRetry, requestFocus = false) }
            is LibraryUiState.Ready -> {
                if (current.media.isEmpty())
                    Box(
                        Modifier.fillMaxWidth().padding(top = 86.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("暂无${label}作品", color = CinemaMuted, fontSize = 13.sp)
                    }
                else
                    LazyVerticalGrid(
                        GridCells.Fixed(4),
                        state = grid,
                        modifier = Modifier.weight(1f).testTag("library-grid"),
                        contentPadding =
                            PaddingValues(start = 57.dp, end = 57.dp, top = 9.dp, bottom = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        items(current.media, key = { it.id }) { media ->
                            if (current.media.indexOf(media) >= current.media.size - 8)
                                LaunchedEffect(media.id) { onLoadMore() }
                            MediaCard(
                                media,
                                { onOpen(media.id) },
                                Modifier.fillMaxWidth()
                                    .restoreFocus(restoreContentFocus && restoreId == media.id)
                                    .onFocusChanged { if (it.isFocused) focusId = media.id },
                            )
                        }
                        if (current.pageError) item { CinemaButton(onLoadMore) { Text("加载失败，重试") } }
                        if (current.loadingMore)
                            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(4) }) {
                                Box(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    com.guhh.joyfin.ui.components.CinemaLoadingIndicator(
                                        "正在载入更多影片",
                                        compact = true,
                                    )
                                }
                            }
                    }
            }
        }
    }
}
