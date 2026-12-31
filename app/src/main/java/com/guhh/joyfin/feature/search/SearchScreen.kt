package com.guhh.joyfin.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.guhh.joyfin.R
import com.guhh.joyfin.ui.components.CinemaButton
import com.guhh.joyfin.ui.components.CinemaIcon
import com.guhh.joyfin.ui.components.CinemaMuted
import com.guhh.joyfin.ui.components.CinemaSearchField
import com.guhh.joyfin.ui.components.ErrorContent
import com.guhh.joyfin.ui.components.MediaCard
import com.guhh.joyfin.ui.focus.restoreFocus
import com.guhh.joyfin.ui.theme.CinemaLayout

@Composable
fun SearchRoute(
    header: @Composable (@Composable (RowScope.() -> Unit)?) -> Unit,
    onOpen: (String) -> Unit,
) {
    val viewModel = hiltViewModel<SearchViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var draft by rememberSaveable { mutableStateOf(viewModel.submittedQuery.value) }
    var focusId by rememberSaveable { mutableStateOf("input") }
    val grid = rememberLazyGridState()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val submit: () -> Unit = {
        viewModel.search(draft)
        grid.requestScrollToItem(0)
        keyboard?.hide()
    }
    val current = state
    val restoreId =
        if (
            current is SearchUiState.Ready &&
                focusId !in setOf("input", "submit") &&
                current.media.none { it.id == focusId }
        )
            "input"
        else focusId
    Box(Modifier.fillMaxSize()) {
        when (current) {
            SearchUiState.Idle -> Unit
            SearchUiState.Loading ->
                com.guhh.joyfin.ui.components.CinemaLoadingScreen(
                    com.guhh.joyfin.ui.components.LoadingLayout.Search
                )
            SearchUiState.Failed ->
                Column(Modifier.padding(start = 48.dp, top = 96.dp)) {
                    ErrorContent(viewModel::retry)
                }
            is SearchUiState.Ready -> {
                if (current.media.isEmpty())
                    Box(
                        Modifier.fillMaxWidth().padding(top = 174.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            stringResource(R.string.search_empty),
                            color = CinemaMuted,
                            fontSize = 13.sp,
                        )
                    }
                else
                    LazyVerticalGrid(
                        GridCells.Fixed(4),
                        state = grid,
                        modifier = Modifier.padding(top = CinemaLayout.headerHeight),
                        contentPadding =
                            PaddingValues(start = 57.dp, end = 57.dp, top = 13.dp, bottom = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        items(current.media, key = { it.id }) { media ->
                            MediaCard(
                                media,
                                { onOpen(media.id) },
                                Modifier.fillMaxWidth()
                                    .restoreFocus(restoreId == media.id)
                                    .onFocusChanged { if (it.isFocused) focusId = media.id },
                            )
                        }
                    }
            }
        }
        header {
            CinemaSearchField(
                draft,
                { draft = it },
                stringResource(R.string.search_hint),
                {
                    submit()
                    focusManager.moveFocus(FocusDirection.Right)
                },
                Modifier.weight(1f).restoreFocus(restoreId == "input").onFocusChanged {
                    if (it.isFocused) focusId = "input"
                },
            )
            CinemaButton(
                submit,
                Modifier.size(32.dp)
                    .restoreFocus(restoreId == "submit")
                    .onFocusChanged {
                        if (it.isFocused) focusId = "submit"
                    }
                    .semantics { contentDescription = "搜索作品" },
                primary = true,
                padding = PaddingValues(0.dp),
                height = 32.dp,
            ) {
                CinemaIcon("search", Modifier.size(15.dp))
            }
        }
    }
}
