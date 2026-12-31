package com.guhh.joyfin.feature.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guhh.joyfin.data.model.Media
import com.guhh.joyfin.data.repository.MediaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

sealed interface SearchUiState {
    data object Idle : SearchUiState

    data object Loading : SearchUiState

    data class Ready(val media: List<Media>) : SearchUiState

    data object Failed : SearchUiState
}

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel
@Inject
constructor(
    repository: MediaRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val query = savedState.getStateFlow("submittedQuery", "")
    val submittedQuery = query
    private val refresh = MutableStateFlow(0)

    val uiState =
        combine(query, refresh) { value, _ -> value }
            .flatMapLatest { value ->
                if (value.isBlank()) flowOf<SearchUiState>(SearchUiState.Idle)
                else
                    repository
                        .searchStream(value)
                        .map<List<Media>, SearchUiState> { items ->
                            SearchUiState.Ready(items)
                        }
                        .onStart { emit(SearchUiState.Loading) }
                        .catch { emit(SearchUiState.Failed) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState.Idle)

    fun search(query: String) {
        savedState["submittedQuery"] = query.trim()
    }

    fun retry() {
        refresh.update { it + 1 }
    }
}
