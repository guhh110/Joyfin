package com.guhh.joyfin

import androidx.lifecycle.SavedStateHandle
import com.guhh.joyfin.data.model.*
import com.guhh.joyfin.data.repository.*
import com.guhh.joyfin.feature.library.*
import com.guhh.joyfin.feature.search.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PagingViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun pageFailureKeepsItemsAndRetriesWithoutDuplicates() = runTest {
        val repo = PagedFake()
        val vm = LibraryViewModel(repo, SavedStateHandle(), LibraryId.Series)
        runCurrent()
        assertEquals(2, (vm.uiState.value as LibraryUiState.Ready).media.size)
        repo.failNext = true
        vm.loadMore()
        runCurrent()
        assertTrue((vm.uiState.value as LibraryUiState.Ready).pageError)
        assertEquals(2, (vm.uiState.value as LibraryUiState.Ready).media.size)
        repo.failNext = false
        vm.loadMore()
        runCurrent()
        assertEquals(
            listOf("1", "2", "3"),
            (vm.uiState.value as LibraryUiState.Ready).media.map { it.id },
        )
    }

    @Test
    fun changingFilterCancelsPendingPage() = runTest {
        val repo = PagedFake()
        val vm = LibraryViewModel(repo, SavedStateHandle(), LibraryId.Series)
        runCurrent()
        repo.slow = true
        vm.loadMore()
        runCurrent()
        vm.selectFilter(LibraryFilter.Unwatched)
        advanceUntilIdle()
        val state = vm.uiState.value as LibraryUiState.Ready
        assertEquals(LibraryFilter.Unwatched, state.filter)
        assertEquals(listOf("filtered"), state.media.map { it.id })
    }

    @Test
    fun filterAndSortSurviveLoadingFailureAndRetry() = runTest {
        val repo = PagedFake()
        val vm = LibraryViewModel(repo, SavedStateHandle(), LibraryId.Series)
        runCurrent()
        repo.queryFails = true
        vm.selectFilter(LibraryFilter.HighRating)
        assertEquals(LibraryFilter.HighRating, vm.uiState.value.filter)
        assertEquals(3, vm.uiState.value.total)
        assertTrue(vm.uiState.value is LibraryUiState.Loading)
        vm.toggleSort()
        assertTrue(vm.uiState.value.sortByRating)
        runCurrent()
        assertTrue(vm.uiState.value is LibraryUiState.Failed)
        assertEquals(LibraryFilter.HighRating, vm.uiState.value.filter)
        assertTrue(vm.uiState.value.sortByRating)
        repo.queryFails = false
        vm.retry()
        runCurrent()
        assertTrue(vm.uiState.value is LibraryUiState.Ready)
        assertEquals(LibraryFilter.HighRating, vm.uiState.value.filter)
        assertTrue(vm.uiState.value.sortByRating)
    }

    @Test
    fun aNewSearchCannotBeOverwrittenByOldResult() = runTest {
        val repo = PagedFake()
        val vm = SearchViewModel(repo, SavedStateHandle())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.search("old")
        runCurrent()
        vm.search("new")
        advanceUntilIdle()
        assertEquals("new", (vm.uiState.value as SearchUiState.Ready).media.single().id)
    }

    private class PagedFake : MediaRepository {
        var failNext = false
        var slow = false
        var queryFails = false

        override fun getMediaStream() = flowOf(emptyList<Media>())

        override suspend fun toggleFavorite(mediaId: String) {}

        override suspend fun getLibraryPage(
            library: LibraryId,
            filter: String,
            ratingSort: Boolean,
            offset: Int,
        ): MediaPage {
            if (queryFails) error("Network")
            if (filter == "Unwatched") return MediaPage(listOf(item("filtered")), 1)
            if (offset > 0) {
                if (slow) delay(1000)
                if (failNext) error("Network")
                return MediaPage(listOf(item("2"), item("3")), 3)
            }
            return MediaPage(listOf(item("1"), item("2")), 3)
        }

        override fun searchStream(query: String) = flow {
            delay(if (query == "old") 1000 else 1)
            emit(listOf(item(query)))
        }

        private fun item(id: String) = FakeMediaRepository.sampleMedia.copy(id = id)
    }
}
