package com.guhh.joyfin.feature.home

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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Ready(val media: List<Media>, val feed: com.guhh.joyfin.data.repository.HomeFeed) :
        HomeUiState

    data object Failed : HomeUiState
}

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel @Inject constructor(repository: MediaRepository) : ViewModel() {
    private val refresh = MutableStateFlow(0)

    val uiState =
        refresh
            .flatMapLatest {
                repository
                    .getHomeStream()
                    .map<com.guhh.joyfin.data.repository.HomeFeed, HomeUiState> {
                        HomeUiState.Ready(
                            (it.featured + it.resume + it.latest + it.rated).distinctBy { m ->
                                m.id
                            },
                            it,
                        )
                    }
                    .onStart { emit(HomeUiState.Loading) }
                    .catch { emit(HomeUiState.Failed) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    fun retry() {
        refresh.update { it + 1 }
    }
}
