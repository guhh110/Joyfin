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
import dev.joyfin.browse.DetailUiState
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
class MovieSectionPagingTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val people = (1..12).map { Person("p$it", "演员$it", "角色$it", "Actor", "") }
    private val related = (1..12).map { Media("film$it", "相关电影$it", "Movie") }
    private fun fixture() = DetailUiState(ready = true, visit = 199, entryType = "Movie",
        item = Media("movie", "电影分区与焦点恢复：长标题布局检查", "Movie", people = people,
            resumeTicks = 100_000_000L, sources = listOf(MediaSource("source", "原始版本", "mkv"))), related = related)

    @Test fun pagingRetainsFocusAndRailPositionsWithoutToolbarBounce() = withMovie { state, _ ->
        transition("detail:play", Key.DirectionDown, "movie:person:p1:演员1:角色1", sample = true)
        transition("movie:person:p1:演员1:角色1", Key.DirectionRight, "movie:person:p2:演员2:角色2")
        transition("movie:person:p2:演员2:角色2", Key.DirectionDown, "movie:related:film1", sample = true)
        transition("movie:related:film1", Key.DirectionRight, "movie:related:film2")
        assertCombinedBounds("movie", "movie:person:p2:演员2:角色2", "movie:related:film2")
        transition("movie:related:film2", Key.DirectionUp, "movie:person:p2:演员2:角色2")
        transition("movie:person:p2:演员2:角色2", Key.DirectionDown, "movie:related:film2")
        compose.onNodeWithTag("header:back").performSemanticsAction(SemanticsActions.RequestFocus)
        transition("header:back", Key.DirectionDown, "movie:related:film2")
        compose.runOnIdle { state.value = state.value.copy(related = listOf(related.first())) }
        await("movie:related:film1")
        transition("movie:related:film1", Key.DirectionUp, "movie:person:p2:演员2:角色2")
        transition("movie:person:p2:演员2:角色2", Key.PageUp, "detail:play")
    }

    @Test fun movieActionsAndVersionDialogRemainReachableAndRestoreFocus() = withMovie { state, plays ->
        compose.onNodeWithTag("detail:play").performClick()
        compose.runOnIdle { assertEquals(listOf(false to null), plays) }
        transition("detail:play", Key.DirectionRight, "detail:play-again")
        compose.onNodeWithTag("detail:play-again").performClick()
        compose.runOnIdle { assertEquals(true to null, plays.last()) }
        transition("detail:play-again", Key.DirectionRight, "favorite")
        transition("favorite", Key.DirectionUp, "header:media-info")
        compose.onNodeWithTag("header:media-info").performClick()
        compose.onNodeWithTag("sheet:close").assertExists()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        await("header:media-info")
        transition("header:media-info", Key.DirectionUp, "header:back")
        transition("header:back", Key.DirectionDown, "header:media-info")
        transition("header:media-info", Key.DirectionDown, "detail:play")
        compose.runOnIdle { state.value = state.value.copy(item = state.value.item!!.copy(resumeTicks = 0)) }
        transition("detail:play", Key.DirectionRight, "favorite")
        // Disabled TV actions keep a focus slot and cannot execute.
        compose.runOnIdle { state.value = state.value.copy(ready = false) }
        transition("favorite", Key.DirectionLeft, "detail:play")
        compose.onNodeWithTag("detail:play").assertIsNotEnabled().performKeyInput { pressKey(Key.DirectionCenter) }
        compose.runOnIdle { assertEquals(2, plays.size) }
    }

    @Test fun loadingEmptyRetryAndRemovedPeopleRemainNavigableWithoutAnimations() = withMovie(scale = 0f) { state, _ ->
        compose.runOnIdle { state.value = state.value.copy(item = state.value.item!!.copy(people = emptyList()),
            related = emptyList(), relatedLoad = RegionLoad(loading = true)) }
        transition("detail:play", Key.PageDown, "movie:empty:related")
        compose.runOnIdle { state.value = state.value.copy(relatedLoad = RegionLoad(error = "offline")) }
        await("movie:related:retry")
        compose.runOnIdle { state.value = state.value.copy(relatedLoad = RegionLoad(loaded = true)) }
        await("movie:empty:related")
        transition("movie:empty:related", Key.PageUp, "detail:play")
        compose.runOnIdle { state.value = state.value.copy(item = state.value.item!!.copy(people = people)) }
        transition("detail:play", Key.PageDown, "movie:person:p1:演员1:角色1")
        compose.runOnIdle { state.value = state.value.copy(item = state.value.item!!.copy(people = emptyList())) }
        await("movie:empty:related")
    }

    @Test fun largeFontAndOffscreenRestorationStayWithinTheViewport() = withMovie(fontScale = 1.5f) { _, _ ->
        transition("detail:play", Key.PageDown, "movie:person:p1:演员1:角色1")
        compose.onNodeWithTag("movie:section:extras").assertDoesNotExist()
        transition("movie:person:p1:演员1:角色1", Key.PageDown, "movie:related:film1")
        for (index in 1..8) transition("movie:related:film$index", Key.DirectionRight, "movie:related:film${index + 1}")
        transition("movie:related:film9", Key.PageUp, "movie:person:p1:演员1:角色1")
        transition("movie:person:p1:演员1:角色1", Key.PageUp, "detail:play")
        transition("detail:play", Key.PageDown, "movie:person:p1:演员1:角色1")
        transition("movie:person:p1:演员1:角色1", Key.PageDown, "movie:related:film9")
        compose.onNodeWithTag("movie:related:film9").assertIsDisplayed()
        val card = compose.onNodeWithTag("movie:related:film9").getUnclippedBoundsInRoot()
        assertTrue(card.top > compose.onNodeWithTag("cinema:header").getUnclippedBoundsInRoot().bottom)
        assertTrue(card.bottom <= compose.onRoot().getUnclippedBoundsInRoot().bottom)
    }

    @Test fun changingFontScaleSplitsAndMergesWithoutLosingTheCurrentCard() {
        val scale = mutableStateOf(1f)
        withMovie(fontScaleState = scale) { _, _ ->
            transition("detail:play", Key.DirectionDown, "movie:person:p1:演员1:角色1")
            transition("movie:person:p1:演员1:角色1", Key.DirectionDown, "movie:related:film1")
            transition("movie:related:film1", Key.DirectionRight, "movie:related:film2")
            compose.runOnIdle { scale.value = 1.5f }
            await("movie:related:film2").assertIsDisplayed()
            compose.onNodeWithTag("movie:section:extras").assertDoesNotExist()
            transition("movie:related:film2", Key.DirectionUp, "movie:person:p1:演员1:角色1")
            compose.runOnIdle { scale.value = 1f }
            await("movie:person:p1:演员1:角色1").assertIsDisplayed()
            compose.onNodeWithTag("movie:section:extras").assertExists()
            transition("movie:person:p1:演员1:角色1", Key.DirectionDown, "movie:related:film2")
        }
    }

    @Test fun successfulEmptyRecommendationsCollapseToPeopleAndBothEmptyStayNavigable() = withMovie { state, _ ->
        transition("detail:play", Key.DirectionDown, "movie:person:p1:演员1:角色1")
        transition("movie:person:p1:演员1:角色1", Key.DirectionDown, "movie:related:film1")
        compose.runOnIdle { state.value = state.value.copy(related = emptyList(), relatedLoad = RegionLoad(loaded = true)) }
        await("movie:person:p1:演员1:角色1")
        compose.onNodeWithTag("movie:section:extras").assertDoesNotExist()
        compose.onNodeWithTag("movie:section:people").assertExists()
        compose.onNodeWithText("相似作品").assertDoesNotExist()
        compose.runOnIdle { state.value = state.value.copy(item = state.value.item!!.copy(people = emptyList())) }
        await("movie:empty:related")
        transition("movie:empty:related", Key.DirectionUp, "detail:play")
    }

    private fun assertCombinedBounds(prefix: String, person: String, film: String) {
        compose.onNodeWithTag("$prefix:section:extras").assertExists()
        val actor = compose.onNodeWithTag(person).getUnclippedBoundsInRoot()
        val card = compose.onNodeWithTag(film).getUnclippedBoundsInRoot()
        assertTrue(actor.top > compose.onNodeWithTag("cinema:header").getUnclippedBoundsInRoot().bottom)
        assertTrue("The two rails must not overlap", actor.bottom < card.top)
        assertTrue("Recommendations remain inside the viewport", card.bottom <= compose.onRoot().getUnclippedBoundsInRoot().bottom)
    }

    private fun transition(from: String, key: Key, to: String, sample: Boolean = false) {
        await(from)
        if (sample) compose.mainClock.autoAdvance = false
        compose.onNodeWithTag(from).performKeyInput { pressKey(key) }
        if (sample) {
            repeat(24) {
                compose.mainClock.advanceTimeBy(16)
                val focused = compose.onAllNodes(isFocused())
                assertTrue("Focus is retained through the handoff", focused.fetchSemanticsNodes().isNotEmpty())
                assertTrue("No toolbar bounce", compose.onAllNodes(isFocused() and
                    (hasTestTag("header:back") or hasTestTag("header:home") or hasTestTag("header:media-info")))
                    .fetchSemanticsNodes().isEmpty())
            }
            compose.mainClock.autoAdvance = true
        }
        await(to)
    }

    private fun await(tag: String): SemanticsNodeInteraction {
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag(tag) and isFocused()).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNodeWithTag(tag).assertIsFocused()
    }

    private fun withMovie(scale: Float = 1f, fontScale: Float = 1f,
        fontScaleState: State<Float> = mutableStateOf(fontScale),
        body: (MutableState<DetailUiState>, MutableList<Pair<Boolean, String?>>) -> Unit) {
        val state = mutableStateOf(fixture())
        val plays = mutableListOf<Pair<Boolean, String?>>()
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity -> activity.setContent {
                BoundlessTheme { CompositionLocalProvider(LocalDeviceLayout provides DeviceLayout(true, 960),
                    LocalMotionScale provides scale, LocalDensity provides Density(LocalDensity.current.density, fontScaleState.value)) {
                    val input = LocalInputModeManager.current
                    LaunchedEffect(Unit) { input.requestInputMode(InputMode.Keyboard) }
                    val actions = BrowseActions(back = {}, home = {}, open = {}, openPerson = {}, selectEpisode = {},
                        retryLibrary = {}, selectSeason = {}, library = { _, _ -> }, search = {}, submitSearch = {},
                        loadMore = {}, settings = {}, favorite = {}, play = { _, start, source -> plays += start to source },
                        retry = {}, logout = {}, setAutoNext = {})
                    AppContent(UiState(page = Page.DETAIL, detail = state.value), actions,
                        ArtworkSource({ "" }, { "" }, { null }, { null }, ""), false, EntryActions({}, { _, _ -> }, {}, {}, {}))
                } }
            } }
            await("detail:play")
            body(state, plays)
        } finally { scenario.close() }
    }
}
