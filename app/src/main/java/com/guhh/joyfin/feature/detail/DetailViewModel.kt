package com.guhh.joyfin.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guhh.joyfin.data.model.Media
import com.guhh.joyfin.data.model.Season
import com.guhh.joyfin.data.repository.MediaRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState

    data class Ready(val media: Media, val selectedSeason: Season?) : DetailUiState

    data object Missing : DetailUiState

    data object Failed : DetailUiState
}

@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModel
@AssistedInject
constructor(
    private val repository: MediaRepository,
    private val savedState: SavedStateHandle,
    @Assisted private val mediaId: String,
) : ViewModel() {
    private val seasonId = savedState.getStateFlow<String?>("selectedSeasonId", null)
    private val refresh = MutableStateFlow(0)
    val uiState =
        refresh
            .flatMapLatest {
                combine(repository.getDetailStream(mediaId), seasonId) { media, selected ->
                        if (media == null) DetailUiState.Missing
                        else
                            DetailUiState.Ready(
                                media,
                                media.seasons.find { it.id == selected }
                                    ?: media.seasons.firstOrNull(),
                            )
                    }
                    .onStart { emit(DetailUiState.Loading) }
                    .catch { emit(DetailUiState.Failed) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState.Loading)

    fun selectSeason(id: String) {
        val state = uiState.value as? DetailUiState.Ready ?: return
        if (state.media.seasons.any { it.id == id }) savedState["selectedSeasonId"] = id
    }

    fun retry() {
        refresh.update { it + 1 }
    }

    private val _operationError = MutableStateFlow<String?>(null)
    val operationError = _operationError.asStateFlow()

    fun toggleFavorite() {
        viewModelScope.launch {
            try {
                repository.toggleFavorite(mediaId)
                _operationError.value = null
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _operationError.value = "收藏更新失败，请重试"
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(mediaId: String): DetailViewModel
    }
}
