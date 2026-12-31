package com.guhh.joyfin

import androidx.lifecycle.SavedStateHandle
import com.guhh.joyfin.data.demo.DemoMediaRepository
import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.feature.detail.DetailUiState
import com.guhh.joyfin.feature.detail.DetailViewModel
import com.guhh.joyfin.feature.home.HomeUiState
import com.guhh.joyfin.feature.home.HomeViewModel
import com.guhh.joyfin.feature.library.LibraryFilter
import com.guhh.joyfin.feature.library.LibraryUiState
import com.guhh.joyfin.feature.library.LibraryViewModel
import com.guhh.joyfin.feature.search.SearchUiState
import com.guhh.joyfin.feature.search.SearchViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FoundationViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun homeRecoversFromFailureAndObservesRepositoryUpdates() = runTest {
        val repository = FakeMediaRepository().apply { fail = true }
        val vm = HomeViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        runCurrent()
        assertEquals(HomeUiState.Failed, vm.uiState.value)
        repository.fail = false
        vm.retry()
        runCurrent()
        assertEquals(
            listOf(FakeMediaRepository.sampleMedia),
            (vm.uiState.value as HomeUiState.Ready).media,
        )
        repository.items.value = emptyList()
        runCurrent()
        assertTrue((vm.uiState.value as HomeUiState.Ready).media.isEmpty())
    }

    @Test
    fun browsingSeasonDoesNotChangeResumeEpisodeAndRestoresSelection() = runTest {
        val repository = FakeMediaRepository()
        val saved = SavedStateHandle()
        val vm = DetailViewModel(repository, saved, "series")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        runCurrent()
        vm.selectSeason("s2")
        runCurrent()
        val state = vm.uiState.value as DetailUiState.Ready
        assertEquals("s2", state.selectedSeason?.id)
        assertEquals("e1", state.media.resumeEpisode?.id)
        val restored =
            DetailViewModel(
                repository,
                SavedStateHandle(
                    mapOf("selectedSeasonId" to saved.get<String>("selectedSeasonId"))
                ),
                "series",
            )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            restored.uiState.collect {}
        }
        runCurrent()
        assertEquals("s2", (restored.uiState.value as DetailUiState.Ready).selectedSeason?.id)
    }

    @Test
    fun missingMediaHasAnExplicitState() = runTest {
        val vm = DetailViewModel(FakeMediaRepository(), SavedStateHandle(), "missing")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        runCurrent()
        assertEquals(DetailUiState.Missing, vm.uiState.value)
    }

    @Test
    fun libraryAppliesFiltersAndRatingSort() = runTest {
        val vm = LibraryViewModel(DemoMediaRepository(), SavedStateHandle(), LibraryId.Series)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        runCurrent()
        assertEquals(7, (vm.uiState.value as LibraryUiState.Ready).media.size)
        vm.selectFilter(LibraryFilter.Unwatched)
        runCurrent()
        assertEquals(
            listOf("流人", "为全人类", "暗黑"),
            (vm.uiState.value as LibraryUiState.Ready).media.map { it.title },
        )
        vm.toggleSort()
        runCurrent()
        assertEquals(
            listOf("暗黑", "为全人类", "流人"),
            (vm.uiState.value as LibraryUiState.Ready).media.map { it.title },
        )
        vm.selectFilter(LibraryFilter.HighRating)
        runCurrent()
        assertEquals(
            listOf("最后生还者", "暗黑", "人生切割术"),
            (vm.uiState.value as LibraryUiState.Ready).media.map { it.title },
        )
    }

    @Test
    fun favoritesAreScopedToTheSelectedTitle() = runTest {
        val repository = FakeMediaRepository()
        repository.items.value += FakeMediaRepository.sampleMedia.copy(id = "other")
        val vm = DetailViewModel(repository, SavedStateHandle(), "series")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        runCurrent()
        vm.toggleFavorite()
        runCurrent()
        assertTrue((vm.uiState.value as DetailUiState.Ready).media.favorite)
        assertFalse(repository.items.value.last().favorite)
        vm.toggleFavorite()
        runCurrent()
        assertFalse((vm.uiState.value as DetailUiState.Ready).media.favorite)
    }

    @Test
    fun favoriteFailureKeepsPriorStateAndCanRetry() = runTest {
        val repository = FakeMediaRepository().apply { favoriteFails = true }
        val vm = DetailViewModel(repository, SavedStateHandle(), "series")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        runCurrent()
        vm.toggleFavorite()
        runCurrent()
        assertFalse((vm.uiState.value as DetailUiState.Ready).media.favorite)
        assertEquals("收藏更新失败，请重试", vm.operationError.value)
        repository.favoriteFails = false
        vm.toggleFavorite()
        runCurrent()
        assertTrue((vm.uiState.value as DetailUiState.Ready).media.favorite)
        assertEquals(null, vm.operationError.value)
    }

    @Test
    fun searchOnlyChangesResultsAfterSubmittingQuery() = runTest {
        val vm = SearchViewModel(FakeMediaRepository(), SavedStateHandle())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        runCurrent()
        assertEquals(SearchUiState.Idle, vm.uiState.value)
        vm.search("  sample  ")
        runCurrent()
        assertEquals(1, (vm.uiState.value as SearchUiState.Ready).media.size)
        vm.search("absent")
        runCurrent()
        assertTrue((vm.uiState.value as SearchUiState.Ready).media.isEmpty())
    }
}
