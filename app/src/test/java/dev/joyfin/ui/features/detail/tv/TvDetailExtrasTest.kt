package dev.joyfin.ui.features.detail.tv

import dev.joyfin.browse.DetailUiState
import dev.joyfin.data.Media
import dev.joyfin.data.Person
import dev.joyfin.data.RegionLoad
import org.junit.Assert.*
import org.junit.Test

class TvDetailExtrasTest {
    @Test fun mergeNormalViewportButKeepLargeFontAndShortScreensSeparate() {
        val sections = listOf("introduction", "episodes", "people", "related")
        assertEquals(listOf("introduction", "episodes", "extras"), tvDetailPages(sections, 540f, 1f))
        assertEquals(sections, tvDetailPages(sections, 540f, 2f))
        assertEquals(sections, tvDetailPages(sections, 400f, 1f))
        assertEquals(listOf("introduction", "related"), tvDetailPages(listOf("introduction", "related"), 540f, 1f))
    }

    @Test fun omitSuccessfulEmptyRelatedWhenPeopleExistButRetainRetryAndBothEmptyStates() {
        val ui = DetailUiState(ready = true, item = Media("movie", "Movie", "Movie",
            people = listOf(Person("p", "Name", "Role", "Actor", ""))), relatedLoad = RegionLoad(loaded = true))
        assertFalse(showTvDetailRelated(ui))
        assertEquals(listOf("introduction", "people"), tvMovieSections(ui))
        assertEquals(listOf("introduction", "episodes", "people"), tvSeriesSections(ui))
        assertTrue(showTvDetailRelated(ui.copy(relatedLoad = RegionLoad(error = "offline"))))
        assertTrue(showTvDetailRelated(ui.copy(relatedLoad = RegionLoad(loading = true))))
        assertTrue(showTvDetailRelated(ui.copy(item = ui.item!!.copy(people = emptyList()))))
    }
}
