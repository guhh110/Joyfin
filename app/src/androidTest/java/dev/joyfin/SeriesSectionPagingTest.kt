package dev.joyfin

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.joyfin.app.Page
import dev.joyfin.app.UiState
import dev.joyfin.browse.*
import dev.joyfin.data.*
import dev.joyfin.ui.AppContent
import dev.joyfin.ui.device.*
import dev.joyfin.ui.features.entry.EntryActions
import dev.joyfin.ui.model.*
import dev.joyfin.ui.theme.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SeriesSectionPagingTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val episodes = (1..15).map { Media("ep$it", "第 $it 集", "Episode", season = 1, episode = it) }
    private val actor = Person("actor", "演员", "主角", "Actor", "")
    private fun fixture() = DetailUiState(ready = true, visit = 99,
        item = Media("series", "分区详情页", "Series", people = listOf(actor)),
        related = listOf(Media("film", "相关作品", "Movie")),
        series = SeriesDetailState("series", seasonId = "s1",
            seasons = SeriesResource.Ready(listOf(Media("s1", "第 1 季", "Season"))),
            episodes = SeriesResource.Ready(episodes), recommendation = SeriesResource.Ready(episodes.first())))

    @Test fun pagingKeepsFocusInContentAndRestoresEachRailAndDialogReturn() = withDetail { state, _ ->
        transition("detail:play", Key.DirectionDown, "series:season", sample = true)
        transition("series:season", Key.DirectionDown, "series:preview:ep1")
        transition("series:preview:ep1", Key.DirectionRight, "series:preview:ep2")
        compose.onNodeWithTag("series:preview:ep2").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("sheet:close").assertExists()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        await("series:preview:ep2")
        transition("series:preview:ep2", Key.DirectionDown, "series:person:actor:演员:主角", sample = true)
        transition("series:person:actor:演员:主角", Key.DirectionDown, "series:related:film", sample = true)
        compose.onNodeWithTag("series:section:extras").assertExists()
        val actorBounds = compose.onNodeWithTag("series:person:actor:演员:主角").getUnclippedBoundsInRoot()
        val relatedBounds = compose.onNodeWithTag("series:related:film").getUnclippedBoundsInRoot()
        assertTrue(actorBounds.bottom < relatedBounds.top)
        assertTrue(relatedBounds.bottom <= compose.onRoot().getUnclippedBoundsInRoot().bottom)
        transition("series:related:film", Key.DirectionUp, "series:person:actor:演员:主角")
        transition("series:person:actor:演员:主角", Key.PageUp, "series:preview:ep2")
        compose.onNodeWithTag("header:back").performSemanticsAction(SemanticsActions.RequestFocus)
        transition("header:back", Key.DirectionDown, "series:preview:ep2")
        // Removing the current rail target repairs within the section, not through the toolbar.
        compose.runOnIdle { state.value = state.value.copy(series = state.value.series!!.copy(episodes = SeriesResource.Ready(emptyList()))) }
        await("series:season")
        transition("series:season", Key.PageUp, "detail:play")
        transition("detail:play", Key.DirectionUp, "header:back")
    }

    @Test fun emptyLoadingRetryAndRemovedPeoplePageRemainNavigableWithAnimationsOff() = withDetail(0f) { state, _ ->
        compose.runOnIdle { state.value = state.value.copy(item = state.value.item!!.copy(people = emptyList()),
            related = emptyList(), relatedLoad = RegionLoad(loading = true)) }
        transition("detail:play", Key.PageDown, "series:season")
        transition("series:season", Key.PageDown, "series:empty:related")
        compose.runOnIdle { state.value = state.value.copy(relatedLoad = RegionLoad(error = "offline")) }
        await("series:related:retry")
        compose.runOnIdle { state.value = state.value.copy(relatedLoad = RegionLoad(loaded = true)) }
        await("series:empty:related")
        transition("series:empty:related", Key.PageUp, "series:season")
        compose.runOnIdle { state.value = state.value.copy(item = state.value.item!!.copy(people = listOf(actor))) }
        transition("series:season", Key.PageDown, "series:person:actor:演员:主角")
        compose.runOnIdle { state.value = state.value.copy(item = state.value.item!!.copy(people = emptyList())) }
        await("series:empty:related")
    }

    @Test fun largeFontKeepsCardsBelowHeaderAndRestoresAnOffscreenEpisode() = withDetail(fontScale = 1.5f) { _, _ ->
        transition("detail:play", Key.PageDown, "series:season")
        transition("series:season", Key.DirectionDown, "series:preview:ep1")
        for (episode in 1..11) transition("series:preview:ep$episode", Key.DirectionRight, "series:preview:ep${episode + 1}")
        transition("series:preview:ep12", Key.PageDown, "series:person:actor:演员:主角")
        transition("series:person:actor:演员:主角", Key.PageDown, "series:related:film")
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val card = compose.onNodeWithTag("series:related:film").getUnclippedBoundsInRoot()
        val header = compose.onNodeWithTag("cinema:header").getUnclippedBoundsInRoot()
        assertTrue("Cards stay below fixed chrome", card.top > header.bottom)
        assertTrue("Large text stays inside viewport", card.bottom <= root.bottom)
        transition("series:related:film", Key.PageUp, "series:person:actor:演员:主角")
        transition("series:person:actor:演员:主角", Key.PageUp, "series:preview:ep12")
        compose.onNodeWithTag("series:preview:ep12").assertIsDisplayed()
        transition("series:preview:ep12", Key.DirectionUp, "series:season")
        compose.onNodeWithTag("series:season").performClick()
        compose.onNodeWithTag("season-choice:s1").assertExists()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        await("series:season")
    }

    private fun transition(from: String, key: Key, to: String, sample: Boolean = false) {
        await(from)
        if (sample) compose.mainClock.autoAdvance = false
        compose.onNodeWithTag(from).performKeyInput { pressKey(key) }
        if (sample) {
            repeat(24) {
                compose.mainClock.advanceTimeBy(16)
                assertTrue("No intermediate toolbar focus", compose.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty())
                assertTrue("Paging must not visit toolbar", compose.onAllNodes(isFocused() and hasTestTag("header:back")).fetchSemanticsNodes().isEmpty())
            }
            compose.mainClock.autoAdvance = true
        }
        await(to)
    }

    private fun await(tag: String): SemanticsNodeInteraction {
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag(tag) and isFocused()).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNodeWithTag(tag).assertIsFocused()
    }

    private fun withDetail(scale: Float = 1f, fontScale: Float = 1f,
        body: (MutableState<DetailUiState>, ActivityScenario<MainActivity>) -> Unit) {
        val state = mutableStateOf(fixture())
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity -> activity.setContent {
                BoundlessTheme { CompositionLocalProvider(LocalDeviceLayout provides DeviceLayout(true, 960), LocalMotionScale provides scale,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    val input = LocalInputModeManager.current
                    LaunchedEffect(Unit) { input.requestInputMode(InputMode.Keyboard) }
                    val actions = BrowseActions(back = {}, home = {}, open = {}, openPerson = {}, selectEpisode = {},
                        retryLibrary = {}, selectSeason = {}, library = { _, _ -> }, search = {}, submitSearch = {},
                        loadMore = {}, settings = {}, favorite = {}, play = { _, _, _ -> }, retry = {}, logout = {}, setAutoNext = {})
                    AppContent(UiState(page = Page.DETAIL, detail = state.value), actions,
                        ArtworkSource({ "" }, { "" }, { null }, { null }, ""), false, EntryActions({}, { _, _ -> }, {}, {}, {}))
                } }
            } }
            await("detail:play")
            body(state, scenario)
        } finally { scenario.close() }
    }
}
