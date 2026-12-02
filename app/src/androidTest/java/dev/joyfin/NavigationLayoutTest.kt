package dev.joyfin

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.joyfin.ui.components.*
import dev.joyfin.ui.device.DeviceLayout
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.interaction.RememberScreenFocus
import dev.joyfin.ui.interaction.focusTarget
import dev.joyfin.ui.model.BrowseActions
import dev.joyfin.ui.theme.BoundlessTheme
import dev.joyfin.ui.theme.Palette
import dev.joyfin.ui.theme.LocalMotionScale
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationLayoutTest {
    @get:Rule val compose = createEmptyComposeRule()
    @get:Rule val testName = TestName()
    private val keys = listOf("home", "tracking", "library", "search", "account").map { "header:$it" }
    private val title = "这是一个很长的页面标题，用于验证大字体与窄屏时不会推移导航按钮".repeat(3)

    private fun withNavigation(tv: Boolean = true, fontScale: Float = 1f, motionScale: Float = 1f,
        artwork: Boolean = false, verify: () -> Unit) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                activity.setContent {
                    BoundlessTheme {
                        val density = LocalDensity.current.density
                        CompositionLocalProvider(LocalDeviceLayout provides DeviceLayout(tv, if (tv) 960 else 360),
                            LocalMotionScale provides motionScale,
                            LocalDensity provides Density(density, fontScale)) {
                            val input = LocalInputModeManager.current
                            LaunchedEffect(Unit) { input.requestInputMode(InputMode.Keyboard) }
                            RememberScreenFocus("nav:idle") {
                                var sheet by remember { mutableStateOf(false) }
                                val actions = BrowseActions(back = {}, home = {}, open = {}, openPerson = {},
                                    selectEpisode = {}, retryLibrary = {}, selectSeason = {}, library = { _, _ -> },
                                    search = { sheet = true }, submitSearch = {}, loadMore = {}, settings = {},
                                    favorite = {}, play = { _, _, _ -> }, retry = {}, logout = {}, setAutoNext = {})
                                Column(Modifier.then(if (tv) Modifier.fillMaxSize() else Modifier.width(360.dp).fillMaxHeight())
                                    .background(if (artwork) Color(0xFFFFBE4F) else Palette.Background)
                                    .testTag("nav:screen").padding(16.dp)) {
                                    if (tv && artwork) ArtworkTextContent {
                                        CinemaHeader(title, actions, back = false, active = "tracking")
                                    }
                                    else if (tv) CinemaHeader(title, actions, back = false, active = "tracking")
                                    else PageHeader(title)
                                    Spacer(Modifier.weight(1f))
                                    ActionButton("其他操作", {}, Modifier.focusTarget("nav:idle"))
                                    if (!tv) MobileBrowseNavigation(actions, "tracking")
                                }
                                if (sheet) Sheet("搜索", { sheet = false }) { Caption("搜索内容") }
                            }
                        }
                    }
                }
            }
            compose.onNodeWithTag("nav:screen").assertIsDisplayed()
            if (tv) compose.waitUntil(5_000) {
                compose.onAllNodes(hasTestTag("nav:idle") and isFocused()).fetchSemanticsNodes().isNotEmpty()
            }
            verify()
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val directory = File(context.filesDir, "navigation-layout").apply { mkdirs() }
            File(directory, "${testName.methodName}.png").outputStream().use {
                compose.onNodeWithTag("nav:screen").captureToImage().asAndroidBitmap()
                    .compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally { scenario.close() }
    }

    private fun focus(tag: String) {
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.RequestFocus)
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasTestTag(tag) and isFocused()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).assertIsFocused()
    }

    private fun assertHints(expected: String? = null) {
        keys.forEach { key ->
            if (key == expected) compose.onNodeWithTag("$key:hint", true).assertIsDisplayed()
            else compose.onNodeWithTag("$key:hint", true).assertDoesNotExist()
        }
    }

    private fun sample(tag: String, top: Boolean): Int {
        val bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        return android.graphics.Color.red(bitmap.getPixel(bitmap.width / 2,
            if (top) 1 else bitmap.height - 12))
    }

    private fun iconBrightness(key: String): Int {
        val bitmap = compose.onNodeWithTag("$key:icon", true).captureToImage().asAndroidBitmap()
        return (0 until bitmap.height).maxOf { y ->
            (0 until bitmap.width).maxOf { x -> android.graphics.Color.red(bitmap.getPixel(x, y)) }
        }
    }

    @Test fun artworkToolbarHasBrightIconsAndSoftShadowsWithoutABackplate() = withNavigation(artwork = true) {
        for (key in keys.filterNot { it == "header:tracking" }) {
            val pixels = compose.onNodeWithTag("$key:icon", true).captureToImage().asAndroidBitmap()
            val colors = (0 until pixels.height).flatMap { y -> (0 until pixels.width).map { x -> pixels.getPixel(x, y) } }
            assertTrue("Idle icon is light on bright art", colors.any { android.graphics.Color.blue(it) > 220 })
            assertTrue("Soft shadow separates the icon from bright artwork", colors.any {
                android.graphics.Color.red(it) < 235 && android.graphics.Color.green(it) < 175 })
            assertFalse("No heavy black keyline remains", colors.any {
                android.graphics.Color.red(it) < 100 && android.graphics.Color.green(it) < 100 })
            // A soft shadow can legitimately reach the tiny glyph capture's corner;
            // the much larger button corner must remain completely untouched.
            val button = compose.onNodeWithTag(key).captureToImage().asAndroidBitmap()
            val corner = button.getPixel(0, 0)
            assertEquals("Button corner retains original artwork, not a tile", 255, android.graphics.Color.red(corner))
            assertEquals(190, android.graphics.Color.green(corner))
            assertEquals(79, android.graphics.Color.blue(corner))
        }
        focus("header:search")
        compose.onNodeWithTag("header:tracking").assertIsSelected()
        compose.onNodeWithTag("header:search").assertIsNotSelected()
        assertHints("header:search")
    }

    @Test fun expandingNamesKeepIconSlotsTitleAndToolbarHeightStable() = withNavigation {
        focus("nav:idle")
        assertHints()
        val titleBounds = compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot
        val toolbarBounds = compose.onNodeWithTag("header:toolbar").fetchSemanticsNode().boundsInRoot
        keys.forEach { key ->
            val before = compose.onNodeWithTag(key, true).fetchSemanticsNode().boundsInRoot
            focus(key)
            assertHints(key)
            val button = compose.onNodeWithTag(key).fetchSemanticsNode().boundsInRoot
            val icon = compose.onNodeWithTag("$key:icon", true).fetchSemanticsNode().boundsInRoot
            assertTrue(button.width > before.width)
            compose.onNodeWithTag(key).assertHeightIsEqualTo(48.dp)
            assertEquals(48f, icon.center.x - button.left, 1f)
            assertEquals(titleBounds, compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot)
            assertEquals(toolbarBounds, compose.onNodeWithTag("header:toolbar").fetchSemanticsNode().boundsInRoot)
            val buttons = keys.map { compose.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot }
            buttons.zipWithNext().forEach { (a, b) -> assertTrue(a.right <= b.left) }
            assertTrue(buttons.first().left >= toolbarBounds.left && buttons.last().right <= toolbarBounds.right)
            compose.onNodeWithTag("header:tracking").assertIsSelected()
            if (key != "header:tracking") compose.onNodeWithTag(key).assertIsNotSelected()
            compose.onNodeWithTag("$key:selection", true).assertDoesNotExist()
        }
        focus("header:home")
        compose.onNodeWithTag("header:home").performKeyInput { pressKey(Key.DirectionRight) }
        compose.onNodeWithTag("header:tracking").assertIsFocused()
        assertHints("header:tracking")
        focus("nav:idle")
        assertHints()
    }

    @Test fun panelHidesInactiveNavigationNameAndRestoresFocusOnReturn() = withNavigation {
        focus("header:search")
        assertHints("header:search")
        compose.onNodeWithTag("header:search").performClick()
        compose.onNodeWithText("搜索内容").assertIsDisplayed()
        assertHints()
        assertTrue("Inactive toolbar loses its outline", sample("header:search", true) < 80)
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag("header:search").assertIsFocused()
        assertHints("header:search")
        assertTrue("Returning restores the toolbar outline", sample("header:search", true) > 180)
    }

    @Test fun toolbarSeparatesStrongerSelectionFromFocusEvenWithAnimationsOff() = withNavigation(motionScale = 0f) {
        focus("header:search")
        assertHints("header:search")
        assertTrue("Focused toolbar has a silver outline", sample("header:search", true) > 180)
        assertTrue("Unfocused selection has no outline", sample("header:tracking", true) < 80)
        val selectedFill = sample("header:tracking", false)
        val idleFill = sample("header:home", false)
        assertTrue("Current page uses a 20 percent fill", selectedFill - idleFill in 45..55)
        assertEquals("Focus does not add selection fill", idleFill, sample("header:search", false))
        assertTrue("Focused icon is bright", iconBrightness("header:search") > 225)
        assertTrue("Selected icon is bright", iconBrightness("header:tracking") > 225)
        assertTrue("Idle icon remains muted", iconBrightness("header:home") < 180)
        compose.onNodeWithTag("header:tracking").assertIsSelected()
        compose.onNodeWithTag("header:search").assertIsNotSelected()
        focus("header:tracking")
        assertEquals(selectedFill, sample("header:tracking", false))
        assertTrue("Selection and focus coexist", sample("header:tracking", true) > 180)
        assertTrue("Old focus outline is cleared", sample("header:search", true) < 80)
        compose.onNodeWithTag("header:tracking").assertIsSelected()
    }

    @Test fun rapidFocusReversalAnimatesWithoutMovingTitleOrOverlappingNeighbours() = withNavigation {
        focus("header:home")
        val header = compose.onNodeWithTag("cinema:header").fetchSemanticsNode().boundsInRoot
        val titleBounds = compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot
        compose.mainClock.autoAdvance = false
        try {
            fun request(key: String) {
                compose.onNodeWithTag(key).performSemanticsAction(SemanticsActions.RequestFocus)
            }
            fun assertGeometry() {
                val buttons = keys.map { compose.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot }
                buttons.zipWithNext().forEach { (a, b) -> assertTrue(a.right <= b.left) }
                assertEquals(header, compose.onNodeWithTag("cinema:header").fetchSemanticsNode().boundsInRoot)
                assertEquals(titleBounds, compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot)
            }
            request("header:tracking")
            compose.mainClock.advanceTimeBy(48)
            val intermediate = compose.onNodeWithTag("header:tracking").fetchSemanticsNode().boundsInRoot.width
            assertGeometry()
            request("header:home")
            compose.mainClock.advanceTimeByFrame()
            val reversed = compose.onNodeWithTag("header:tracking").fetchSemanticsNode().boundsInRoot.width
            assertTrue("Reversal continues from its current size", kotlin.math.abs(reversed - intermediate) < 32f)
            assertGeometry()
            compose.mainClock.advanceTimeBy(220)
            assertHints("header:home")
            compose.onNodeWithTag("header:tracking").assertWidthIsEqualTo(48.dp)
        } finally { compose.mainClock.autoAdvance = true }
    }

    @Test fun tvLargeTitleIsSingleLineWithQuietTypography() = withNavigation(fontScale = 2f) {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(title).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val result = results.single()
        assertEquals(1, result.lineCount)
        assertTrue(result.isLineEllipsized(0))
        assertEquals(20.sp, result.layoutInput.style.fontSize)
        assertEquals(FontWeight.Normal, result.layoutInput.style.fontWeight)
        compose.onNodeWithText("JOYFIN / CINERAMA").assertDoesNotExist()
        focus("header:account")
        assertHints("header:account")
    }

    @Test fun mobileKeepsLabelsAndSingleLineTitleAtLargeFont() = withNavigation(tv = false, fontScale = 2f) {
        listOf("首页", "追剧", "片库", "搜索").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(title).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        assertEquals(1, results.single().lineCount)
        assertTrue(results.single().isLineEllipsized(0))
        assertEquals(18.sp, results.single().layoutInput.style.fontSize)
        assertEquals(FontWeight.Medium, results.single().layoutInput.style.fontWeight)
        compose.onNode(hasText("追剧") and isSelected()).assertIsSelected()
        compose.onNode(hasText("首页") and hasClickAction()).performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNode(hasText("首页") and hasClickAction()).assertIsFocused().assertIsNotSelected()
    }
}
