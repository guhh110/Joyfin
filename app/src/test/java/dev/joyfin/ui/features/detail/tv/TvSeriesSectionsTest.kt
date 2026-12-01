package dev.joyfin.ui.features.detail.tv

import dev.joyfin.browse.DetailUiState
import dev.joyfin.data.Media
import dev.joyfin.data.Person
import dev.joyfin.data.RegionLoad
import org.junit.Assert.*
import org.junit.Test

class TvSeriesSectionsTest {
    @Test fun emptyPeopleDoNotReserveAPageButRelatedEmptyStateRemainsReachable() {
        assertEquals(listOf("introduction", "episodes", "related"), tvSeriesSections(DetailUiState(ready = true)))
        assertEquals(listOf("introduction", "episodes", "people", "related"),
            tvSeriesSections(DetailUiState(busy = true)))
    }

    @Test fun loadingEmptyAndErrorHaveStableEntryTargets() {
        assertEquals("series:empty:related", tvSeriesEntryTarget(DetailUiState(), "related"))
        assertEquals("series:empty:related", tvSeriesEntryTarget(DetailUiState(relatedLoad = RegionLoad(loading = true)), "related"))
        assertEquals("series:related:retry", tvSeriesEntryTarget(DetailUiState(relatedLoad = RegionLoad(error = "offline")), "related"))
        assertEquals("series:related:film", tvSeriesEntryTarget(DetailUiState(related = listOf(Media("film", "Film", "Movie"))), "related"))
    }

    @Test fun focusTargetsMapToTheirOwnPageWithoutSendingDialogReturnsToIntroduction() {
        assertEquals("episodes", tvSeriesSectionForTarget("series:preview:episode-12"))
        assertEquals("episodes", tvSeriesSectionForTarget("series:seasons:retry"))
        assertEquals("related", tvSeriesSectionForTarget("series:related:retry"))
        assertEquals("people", tvSeriesSectionForTarget("series:person:actor:name:role"))
        assertEquals("introduction", tvSeriesSectionForTarget("recommendation:retry"))
        assertNull(tvSeriesSectionForTarget("header:back"))
        val actor = Person("actor", "Name", "Role", "Actor", "")
        assertEquals("series:person:actor:Name:Role", tvSeriesEntryTarget(
            DetailUiState(item = Media("series", "Series", "Series", people = listOf(actor))), "people"))
    }
}
