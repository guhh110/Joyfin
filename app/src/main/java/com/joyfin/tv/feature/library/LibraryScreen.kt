package com.joyfin.tv.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.joyfin.tv.R
import com.joyfin.tv.data.model.LibraryId
import com.joyfin.tv.ui.components.CinemaButton
import com.joyfin.tv.ui.components.CinemaMuted
import com.joyfin.tv.ui.components.ErrorContent
import com.joyfin.tv.ui.components.MediaCard
import com.joyfin.tv.ui.components.libraryName
import com.joyfin.tv.ui.focus.restoreFocus
import com.joyfin.tv.ui.theme.CinemaLayout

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
    var focusId by rememberSaveable { mutableStateOf(LibraryFilter.All.name) }
    val grid = rememberLazyGridState()
    var handledTop by rememberSaveable { mutableStateOf(topRequest) }
    val label = libraryName(libraryId)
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
            (state as? LibraryUiState.Ready)?.let {
                Text("${it.total} 部作品", fontSize = 11.sp, color = CinemaMuted)
            }
        }
        when (val current = state) {
            LibraryUiState.Loading ->
                Text(stringResource(R.string.loading), Modifier.padding(48.dp))
            LibraryUiState.Failed ->
                Column(Modifier.padding(48.dp)) { ErrorContent(viewModel::retry) }
            is LibraryUiState.Ready -> {
                val restoreId =
                    focusId.takeIf { id ->
                        id == "sort" ||
                            LibraryFilter.entries.any { it.name == id } ||
                            current.media.any { it.id == id }
                    } ?: current.filter.name
                Row(
                    Modifier.fillMaxWidth()
                        .padding(start = 48.dp, top = 18.dp, end = 48.dp, bottom = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LibraryFilter.entries.forEach { filter ->
                        CinemaButton(
                            {
                                viewModel.selectFilter(filter)
                                grid.requestScrollToItem(0)
                            },
                            Modifier.restoreFocus(restoreContentFocus && restoreId == filter.name)
                                .onFocusChanged { if (it.isFocused) focusId = filter.name },
                            primary = filter == current.filter,
                            selected = filter == current.filter,
                            pill = true,
                        ) {
                            Text(filter.label, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    CinemaButton(
                        {
                            viewModel.toggleSort()
                            grid.requestScrollToItem(0)
                        },
                        Modifier.restoreFocus(restoreContentFocus && restoreId == "sort")
                            .onFocusChanged { if (it.isFocused) focusId = "sort" },
                        pill = true,
                    ) {
                        Text(
                            if (current.sortByRating) "↧  评分优先  ⌄" else "↧  最近添加  ⌄",
                            fontSize = 11.sp,
                        )
                    }
                }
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
                        modifier = Modifier.weight(1f),
                        contentPadding =
                            PaddingValues(start = 57.dp, end = 57.dp, top = 9.dp, bottom = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        items(current.media, key = { it.id }) { media ->
                            if (current.media.indexOf(media) >= current.media.size - 8)
                                LaunchedEffect(media.id) { viewModel.loadMore() }
                            MediaCard(
                                media,
                                { onOpen(media.id) },
                                Modifier.fillMaxWidth()
                                    .restoreFocus(restoreContentFocus && restoreId == media.id)
                                    .onFocusChanged { if (it.isFocused) focusId = media.id },
                            )
                        }
                        if (current.pageError)
                            item { CinemaButton(viewModel::loadMore) { Text("加载失败，重试") } }
                    }
            }
        }
    }
}
