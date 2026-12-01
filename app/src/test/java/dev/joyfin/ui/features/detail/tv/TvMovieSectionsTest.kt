package dev.joyfin.ui.features.detail.tv

import dev.joyfin.browse.DetailUiState
import dev.joyfin.data.Media
import dev.joyfin.data.Person
import dev.joyfin.data.RegionLoad
import org.junit.Assert.*
import org.junit.Test

class TvMovieSectionsTest {
    @Test fun moviesSkipEmptyPeopleButRetainLoadingAndRelatedPages() {
        assertEquals(listOf("introduction", "related"), tvMovieSections(DetailUiState(ready = true)))
        assertEquals(listOf("introduction", "people", "related"), tvMovieSections(DetailUiState(busy = true)))
        assertEquals(listOf("introduction", "people", "related"), tvMovieSections(DetailUiState(ready = true,
            item = Media("movie", "Movie", "Movie", people = listOf(Person("p", "Name", "Role", "Actor", ""))))))
    }

    @Test fun emptyLoadingAndErrorTargetsStayInTheirSection() {
        assertEquals("movie:empty:related", tvMovieEntryTarget(DetailUiState(), "related"))
        assertEquals("movie:empty:related", tvMovieEntryTarget(DetailUiState(relatedLoad = RegionLoad(loading = true)), "related"))
        assertEquals("movie:related:retry", tvMovieEntryTarget(DetailUiState(relatedLoad = RegionLoad(error = "offline")), "related"))
        assertEquals("movie:related:film", tvMovieEntryTarget(DetailUiState(related = listOf(Media("film", "Film", "Movie"))), "related"))
        assertEquals("related", tvMovieSectionForTarget("movie:related:retry"))
        assertEquals("people", tvMovieSectionForTarget("movie:person:id:name:role"))
        assertEquals("introduction", tvMovieSectionForTarget("header:media-info"))
        assertNull(tvMovieSectionForTarget("header:back"))
    }
}
