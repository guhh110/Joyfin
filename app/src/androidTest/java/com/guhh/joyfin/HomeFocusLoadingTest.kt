package com.guhh.joyfin

import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.guhh.joyfin.app.CinemaHeader
import com.guhh.joyfin.app.navigation.Destination
import com.guhh.joyfin.data.demo.DemoMediaRepository
import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.data.repository.HomeFeed
import com.guhh.joyfin.feature.home.HomeScreen
import com.guhh.joyfin.feature.library.LibraryFilter
import com.guhh.joyfin.feature.library.LibraryScreen
import com.guhh.joyfin.feature.library.LibraryUiState
import com.guhh.joyfin.ui.components.CinemaLoadingIndicator
import com.guhh.joyfin.ui.components.CinemaLoadingScreen
import com.guhh.joyfin.ui.components.LoadingLayout
import com.guhh.joyfin.ui.theme.JoyfinTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class HomeFocusLoadingTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun dpadUpAndHeaderFocusRestoreCompleteHero() {
        val media = runBlocking { DemoMediaRepository().getMediaStream().first() }
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                JoyfinTheme {
                    var topRequest by remember { mutableIntStateOf(0) }
                    val requesters = remember { List(4) { FocusRequester() } }
                    val contentFocus = remember { FocusRequester() }
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize().focusRequester(contentFocus).focusGroup()) {
                            HomeScreen(
                                media,
                                HomeFeed(media.take(4), media.take(4), media, media.reversed()),
                                {},
                                {},
                                topRequest,
                                true,
                            )
                        }
                        CinemaHeader(
                            Destination.Home,
                            LibraryId.entries,
                            requesters[0],
                            requesters[1],
                            requesters[2],
                            requesters[3],
                            {},
                            {},
                            {},
                            {},
                            null,
                            onHeaderFocus = { if (it) topRequest++ },
                            contentFocus = contentFocus,
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("播放").assertIsFocused()
        repeat(3) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        assertNotEquals(
            "Should scroll into lower shelves before testing return",
            "item=0;offset=0",
            position(),
        )
        var steps = 0
        while (steps < 6 && position() != "item=0;offset=0") {
            press(KeyEvent.KEYCODE_DPAD_UP)
            steps++
        }
        compose.waitUntil(10000) { position() == "item=0;offset=0" }
        assertHeroVisible()
        screenshot("home-up-restored")

        // Verify the hero path separately, independent of spatial choice of play/detail/header.
        compose.onNodeWithText("播放").performSemanticsAction(SemanticsActions.RequestFocus) { it() }
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_UP)
        compose.waitUntil(10000) { position() == "item=0;offset=0" }
        assertHeroVisible()

        // Header receives focus directly from a lower row, including a horizontally distant card.
        compose.onNodeWithText("播放").performSemanticsAction(SemanticsActions.RequestFocus) { it() }
        repeat(3) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        assertNotEquals("item=0;offset=0", position())
        compose.onNodeWithText("首页").performSemanticsAction(SemanticsActions.RequestFocus) { it() }
        compose.waitUntil(10000) { position() == "item=0;offset=0" }
        compose.onNodeWithText("首页").assertIsFocused()
        assertHeroVisible()
        screenshot("home-header-restored")
        // Move across unselected tabs without activating them, then leave the header.
        repeat(3) { press(KeyEvent.KEYCODE_DPAD_RIGHT) }
        compose.onNodeWithText("欧美剧").assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithText("欧美剧").assertIsNotFocused()
        compose.onNodeWithTag("home-content").onChildren().assertAny(hasAnyDescendant(isFocused()))
        for (label in listOf("首页", "日番", "国漫", "欧美剧")) {
            compose.onNodeWithText(label).performSemanticsAction(SemanticsActions.RequestFocus) {
                it()
            }
            press(KeyEvent.KEYCODE_DPAD_DOWN)
            compose.onNodeWithText(label).assertIsNotFocused()
            compose
                .onNodeWithTag("home-content")
                .onChildren()
                .assertAny(hasAnyDescendant(isFocused()))
        }
    }

    @Test
    fun headerCanExitToLibraryDuringLoadingEmptyFailureAndReady() {
        val media = runBlocking { DemoMediaRepository().getMediaStream().first() }
        var state by mutableStateOf<LibraryUiState>(LibraryUiState.Loading())
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                JoyfinTheme {
                    val requesters = remember { List(4) { FocusRequester() } }
                    val content = remember { FocusRequester() }
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize().focusRequester(content).focusGroup()) {
                            LibraryScreen("测试片库", state, 0, true, {}, {}, {}, {}, {})
                        }
                        CinemaHeader(
                            Destination.Library(LibraryId.Series),
                            LibraryId.entries,
                            requesters[0],
                            requesters[1],
                            requesters[2],
                            requesters[3],
                            {},
                            {},
                            {},
                            {},
                            null,
                            contentFocus = content,
                        )
                    }
                }
            }
        }
        for (next in
            listOf(
                LibraryUiState.Loading(),
                LibraryUiState.Ready(emptyList(), LibraryFilter.All, false),
                LibraryUiState.Failed(LibraryFilter.All, false, null),
                LibraryUiState.Ready(media, LibraryFilter.All, false),
            )) {
            compose.runOnIdle { state = next }
            for (label in listOf("首页", "日番", "国漫", "欧美剧")) {
                compose.onNodeWithText(label).performSemanticsAction(
                    SemanticsActions.RequestFocus
                ) {
                    it()
                }
                press(KeyEvent.KEYCODE_DPAD_DOWN)
                compose.onNodeWithText(label).assertIsNotFocused()
                compose.onNodeWithTag("library-filters").assert(hasAnyDescendant(isFocused()))
            }
            for (label in listOf("搜索", "设置", "账号")) {
                compose.onNodeWithContentDescription(label).performSemanticsAction(
                    SemanticsActions.RequestFocus
                ) {
                    it()
                }
                press(KeyEvent.KEYCODE_DPAD_DOWN)
                compose.onNodeWithContentDescription(label).assertIsNotFocused()
                compose.onNodeWithTag("library-filters").assert(hasAnyDescendant(isFocused()))
            }
        }
    }

    @Test
    fun libraryFiltersKeepFocusOutsideLoadingGrid() {
        var state by
            mutableStateOf<LibraryUiState>(
                LibraryUiState.Ready(emptyList(), LibraryFilter.All, false, 10)
            )
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                JoyfinTheme {
                    LibraryScreen(
                        "欧美剧",
                        state,
                        0,
                        true,
                        {},
                        { state = LibraryUiState.Loading(it, state.sortByRating, state.total) },
                        {
                            state =
                                LibraryUiState.Loading(
                                    state.filter,
                                    !state.sortByRating,
                                    state.total,
                                )
                        },
                        {},
                        {},
                    )
                }
            }
        }
        compose.waitForIdle()
        val filtersBounds =
            compose.onNodeWithTag("library-filters").fetchSemanticsNode().boundsInRoot
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithText("未看").assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithText("未看").assertIsFocused().assertIsSelected()
        compose.onNodeWithText("10 部作品").assertIsDisplayed()
        val loadingBounds =
            compose.onNodeWithTag("loading-library").fetchSemanticsNode().boundsInRoot
        assertTrue("Loading must start below filters", loadingBounds.top >= filtersBounds.bottom)
        assertEquals(
            filtersBounds,
            compose.onNodeWithTag("library-filters").fetchSemanticsNode().boundsInRoot,
        )
        // Continue navigating and submitting while the earlier query is still loading.
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithText("高分").assertIsFocused().assertIsSelected()
        screenshot("library-filter-loading")
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithText("评分优先").assertIsFocused()
        compose.runOnIdle {
            state = LibraryUiState.Failed(state.filter, state.sortByRating, state.total)
        }
        compose.onNodeWithText("评分优先").assertIsFocused()
        compose.onNodeWithText("高分").assertIsSelected()
        compose.runOnIdle {
            state = LibraryUiState.Ready(emptyList(), state.filter, state.sortByRating, 0)
        }
        compose.onNodeWithText("评分优先").assertIsFocused()
        compose.onNodeWithText("0 部作品").assertIsDisplayed()
        compose.onNodeWithTag("loading-library").assertDoesNotExist()
    }

    @Test
    fun pageSkeletonsAreVisibleAndNeverFocusable() {
        var layout by mutableStateOf(LoadingLayout.Home)
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                JoyfinTheme { CinemaLoadingScreen(layout) }
            }
        }
        for (value in LoadingLayout.entries) {
            compose.runOnIdle { layout = value }
            compose.waitForIdle()
            compose.onNodeWithTag("loading-" + value.name.lowercase()).assertIsDisplayed()
            compose.onAllNodes(hasClickAction()).assertCountEquals(0)
            compose
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Focused))
                .assertCountEquals(0)
            screenshot("loading-" + value.name.lowercase())
        }
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                JoyfinTheme {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        CinemaLoadingIndicator("正在准备播放")
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("loading-indicator").assertIsDisplayed()
        screenshot("loading-player")
    }

    private fun assertHeroVisible() {
        val hero = compose.onNodeWithTag("home-hero").fetchSemanticsNode().boundsInRoot
        assertEquals(0f, hero.top, 1f)
        assertEquals(704f, hero.height, 2f)
        compose.onNodeWithText("今晚精选").assertIsDisplayed()
        val play = compose.onNodeWithText("播放").fetchSemanticsNode().boundsInRoot
        assertTrue("Main action must remain below header", play.top > 162f)
    }

    private fun position() =
        compose
            .onNodeWithTag("home-content")
            .fetchSemanticsNode()
            .config[SemanticsProperties.StateDescription]

    private fun press(code: Int) {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(code)
        compose.waitForIdle()
    }

    private fun screenshot(name: String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(
                InstrumentationRegistry.getInstrumentation()
                    .uiAutomation
                    .executeShellCommand("screencap -p /sdcard/Download/joyfin-" + name + ".png")
            )
            .use { it.readBytes() }
    }
}
