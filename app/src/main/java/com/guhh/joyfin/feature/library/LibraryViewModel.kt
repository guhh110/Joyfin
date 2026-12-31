package com.guhh.joyfin.feature.library

import androidx.lifecycle.*
import com.guhh.joyfin.data.model.*
import com.guhh.joyfin.data.repository.MediaRepository
import dagger.assisted.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

sealed interface LibraryUiState {
    val filter: LibraryFilter
    val sortByRating: Boolean
    val total: Int?

    data class Loading(
        override val filter: LibraryFilter = LibraryFilter.All,
        override val sortByRating: Boolean = false,
        override val total: Int? = null,
    ) : LibraryUiState

    data class Ready(
        val media: List<Media>,
        override val filter: LibraryFilter,
        override val sortByRating: Boolean,
        override val total: Int = media.size,
        val loadingMore: Boolean = false,
        val pageError: Boolean = false,
    ) : LibraryUiState

    data class Failed(
        override val filter: LibraryFilter,
        override val sortByRating: Boolean,
        override val total: Int?,
    ) : LibraryUiState
}

enum class LibraryFilter(val label: String) {
    All("全部"),
    Unwatched("未看"),
    HighRating("高分"),
    FourKHdr("4K HDR"),
}

@HiltViewModel(assistedFactory = LibraryViewModel.Factory::class)
class LibraryViewModel
@AssistedInject
constructor(
    private val repository: MediaRepository,
    private val savedState: SavedStateHandle,
    @Assisted private val libraryId: LibraryId,
) : ViewModel() {
    private val state = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading())
    val uiState = state.asStateFlow()
    private var job: Job? = null
    private var pageJob: Job? = null
    private val filter
        get() = LibraryFilter.valueOf(savedState["libraryFilter"] ?: LibraryFilter.All.name)

    private val rating
        get() = savedState.get<Boolean>("librarySort") ?: false

    init {
        retry()
    }

    fun retry() {
        pageJob?.cancel()
        job?.cancel()
        val requestedFilter = filter
        val requestedRating = rating
        val previousTotal = state.value.total
        state.value = LibraryUiState.Loading(requestedFilter, requestedRating, previousTotal)
        job = viewModelScope.launch {
            try {
                val page =
                    repository.getLibraryPage(libraryId, requestedFilter.name, requestedRating, 0)
                state.value =
                    LibraryUiState.Ready(page.items, requestedFilter, requestedRating, page.total)
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
                state.value = LibraryUiState.Failed(requestedFilter, requestedRating, previousTotal)
            }
        }
    }

    fun loadMore() {
        val current = state.value as? LibraryUiState.Ready ?: return
        if (current.loadingMore || current.media.size >= current.total) return
        state.value = current.copy(loadingMore = true)
        pageJob = viewModelScope.launch {
            try {
                val page =
                    repository.getLibraryPage(
                        libraryId,
                        current.filter.name,
                        current.sortByRating,
                        current.media.size,
                    )
                state.value =
                    current.copy(
                        media = (current.media + page.items).distinctBy { it.id },
                        total = page.total,
                    )
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
                state.value = current.copy(pageError = true)
            }
        }
    }

    fun selectFilter(value: LibraryFilter) {
        savedState["libraryFilter"] = value.name
        retry()
    }

    fun toggleSort() {
        savedState["librarySort"] = !rating
        retry()
    }

    @AssistedFactory
    interface Factory {
        fun create(libraryId: LibraryId): LibraryViewModel
    }
}
