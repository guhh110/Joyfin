package dev.joyfin

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.joyfin.ui.components.*
import dev.joyfin.ui.device.DeviceLayout
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.features.entry.components.EntryTextField
import dev.joyfin.ui.features.entry.components.EntryButton
import dev.joyfin.ui.features.player.components.PlayerToggleButton
import dev.joyfin.ui.interaction.RememberScreenFocus
import dev.joyfin.ui.interaction.focusTarget
import dev.joyfin.ui.theme.BoundlessTheme
import dev.joyfin.ui.theme.Palette
import dev.joyfin.ui.theme.LocalMotionScale
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class InteractionStateTest {
    @get:Rule val compose = createEmptyComposeRule()
    @get:Rule val testName = TestName()
    private lateinit var interactions: MutableInteractionSource

    private fun withStates(tv: Boolean = true, selectionFeedback: Boolean = true, verify: () -> Unit) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                activity.setContent {
                    BoundlessTheme {
                        CompositionLocalProvider(LocalDeviceLayout provides DeviceLayout(tv, 960)) {
                            val input = LocalInputModeManager.current
                            LaunchedEffect(Unit) { input.requestInputMode(InputMode.Keyboard) }
                            RememberScreenFocus("states:idle") {
                                var selected by remember { mutableStateOf("selected") }
                                var sheet by remember { mutableStateOf(false) }
                                interactions = remember { MutableInteractionSource() }
                                Column(Modifier.fillMaxSize().background(Palette.Background)
                                    .testTag("states:screen").padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    SectionTitle("交互状态")
                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Caption("灰底表示当前值，细框表示焦点")
                                            ChoiceRow("未选中", Modifier.focusTarget("states:idle"), selected = selected == "idle") { selected = "idle" }
                                            ChoiceRow("已选中", Modifier.focusTarget("states:selected"), selected = selected == "selected",
                                                selectionFeedback = selectionFeedback) { selected = "selected" }
                                            ChoiceRow("不可用", Modifier.focusTarget("states:disabled"), enabled = false) { selected = "disabled" }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextTab("全部", {}, true, Modifier.focusTarget("states:tab-selected"))
                                                TextTab("未看", {}, false, Modifier.focusTarget("states:tab"))
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            ActionButton("播放", {}, Modifier.focusTarget("states:primary"), primary = true, icon = Glyph.Play)
                                            FocusSurface({}, Modifier.width(120.dp).height(52.dp).focusTarget("states:press"),
                                                transparent = true, interactionSource = interactions) { Caption("普通操作") }
                                            IconButton("收藏", Glyph.Heart, {}, Modifier.focusTarget("states:icon"), selected = true)
                                            ActionButton("打开面板", { sheet = true }, Modifier.focusTarget("states:dialog"))
                                            EntryTextField("搜索", rememberTextFieldState(), "片名、剧名或关键词",
                                                Modifier.focusTarget("states:input"), onSubmit = {})
                                        }
                                    }
                                }
                                if (sheet) Sheet("状态面板", { sheet = false }, initialFocus = "states:choice") {
                                    ChoiceRow("当前选项", Modifier.focusTarget("states:choice"), selected = true) {}
                                }
                            }
                        }
                    }
                }
            }
            verify()
            compose.waitForIdle()
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val directory = File(instrumentation.targetContext.filesDir, "interaction-states").apply { mkdirs() }
            File(directory, "${testName.methodName}.png").outputStream().use {
                compose.onNodeWithTag("states:screen").captureToImage().asAndroidBitmap()
                    .compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally { scenario.close() }
    }

    private fun focus(tag: String) {
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag(tag).assertIsFocused()
    }

    private fun pixels(tag: String): List<Int> {
        val bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        return List(bitmap.width * bitmap.height) { bitmap.getPixel(it % bitmap.width, it / bitmap.width) }
    }

    private fun white(pixels: List<Int>) = pixels.count {
        android.graphics.Color.red(it) > 185 && android.graphics.Color.green(it) > 185 && android.graphics.Color.blue(it) > 185
    }

    private fun green(pixels: List<Int>) = pixels.count {
        android.graphics.Color.green(it) > android.graphics.Color.red(it) * 2 &&
            android.graphics.Color.green(it) > android.graphics.Color.blue(it) * 1.2f
    }

    @Test fun tvFocusNeverChangesSelection() = withStates {
        compose.onNodeWithTag("states:selected").assertIsSelected()
        compose.onNodeWithTag("states:idle").assertIsNotSelected()
        focus("states:idle")
        val idle = pixels("states:idle")
        assertEquals(0, green(idle))
        compose.onNodeWithTag("states:idle").performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithTag("states:selected").assertIsFocused().assertIsSelected()
        compose.onNodeWithTag("states:idle").assertIsNotSelected()
        val selectedFocus = pixels("states:selected")
        focus("states:primary")
        val selected = pixels("states:selected")
        assertEquals(0, green(selected))
        assertEquals(0, green(selectedFocus))
        assertTrue(white(selected) > 100)
        assertTrue(white(selectedFocus) > white(selected) + 100)
        val selectedImage = compose.onNodeWithTag("states:selected").captureToImage().asAndroidBitmap()
        val idleImage = compose.onNodeWithTag("states:idle").captureToImage().asAndroidBitmap()
        assertTrue("Stored value uses a quiet fill independent of focus",
            android.graphics.Color.red(selectedImage.getPixel(selectedImage.width / 2, selectedImage.height / 2)) >
                android.graphics.Color.red(idleImage.getPixel(idleImage.width / 2, idleImage.height / 2)))
        focus("states:selected")
    }

    @Test fun pressingChoiceIsRequiredToChangeValue() = withStates {
        focus("states:idle")
        compose.onNodeWithTag("states:selected").assertIsSelected()
        compose.onNodeWithTag("states:idle").performKeyInput { pressKey(Key.DirectionCenter) }
        compose.onNodeWithTag("states:idle").assertIsSelected()
        compose.onNodeWithTag("states:selected").assertIsNotSelected()
    }

    @Test fun focusOnlyCategoryRetainsSemanticsWithoutSelectionDecoration() = withStates(selectionFeedback = false) {
        focus("states:idle")
        compose.onNodeWithTag("states:selected").assertIsSelected()
        val image = compose.onNodeWithTag("states:selected").captureToImage().asAndroidBitmap()
        assertTrue(android.graphics.Color.red(image.getPixel(image.width / 2, image.height / 2)) < 5)
        focus("states:selected")
        compose.onNodeWithTag("states:selected").assertIsFocused().assertIsSelected()
    }

    @Test fun lightPrimaryActionRemainsWhiteWithoutAnyFocusRing() = withStates {
        assertPrimaryTop("states:primary", 255)
        focus("states:primary")
        assertPrimaryTop("states:primary", 255)
        compose.onNodeWithTag("states:primary").assertIsNotSelected()
    }

    private fun assertPrimaryTop(tag: String, expectedRed: Int) {
        val image = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        // A single solid surface from the edge inward: no silver rim or dark separator.
        (2..14).forEach { y ->
            assertEquals("Solid primary surface on $tag at y=$y", expectedRed.toFloat(),
                android.graphics.Color.red(image.getPixel(image.width / 2, y)).toFloat(), 2f)
        }
    }

    private fun assertPrimaryContent(tag: String) {
        val image = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val xs = image.width / 5 until image.width * 4 / 5
        val ys = image.height / 3 until image.height * 2 / 3
        val red = ys.flatMap { y -> xs.map { x -> android.graphics.Color.red(image.getPixel(x, y)) } }
        assertTrue("Primary content must stay dark on $tag", red.count { it < 30 } > 10)
    }

    private fun withPrimaryStates(tv: Boolean = true, motionScale: Float = 1f,
        lightBackground: Boolean = false, fontScale: Float = 1f, scrollSheet: Boolean = false, verify: () -> Unit) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                activity.setContent {
                    BoundlessTheme {
                        val density = LocalDensity.current.density
                        CompositionLocalProvider(LocalDeviceLayout provides DeviceLayout(tv, 960),
                            LocalMotionScale provides motionScale,
                            LocalDensity provides Density(density, fontScale)) {
                            val input = LocalInputModeManager.current
                            LaunchedEffect(Unit) { input.requestInputMode(if (tv) InputMode.Keyboard else InputMode.Touch) }
                            RememberScreenFocus("primary:idle") {
                                var sheet by remember { mutableStateOf(false) }
                                interactions = remember { MutableInteractionSource() }
                                Column(Modifier.fillMaxSize().background(if (lightBackground) Color(0xFFB0B0B0) else Color.Black)
                                    .testTag("primary:screen").padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ActionButton("其他操作", {}, Modifier.focusTarget("primary:idle"))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        ActionButton("主操作", { sheet = true }, Modifier.focusTarget("primary:action"),
                                            primary = true, icon = Glyph.Play)
                                        ActionButton("不可执行", { error("Disabled primary executed") },
                                            Modifier.focusTarget("primary:disabled"), primary = true, enabled = false)
                                        PlayerToggleButton(false, true, {}, Modifier.focusTarget("primary:circle"))
                                    }
                                    Column(Modifier.width(280.dp).verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                                        EntryButton("连接服务器", {}, Modifier.focusTarget("primary:entry"), interactionSource = interactions)
                                    }
                                    Box(Modifier.width(280.dp)) {
                                        EntryButton("连接中", {}, Modifier.focusTarget("primary:busy"), busy = true)
                                    }
                                }
                                if (sheet) {
                                    if (scrollSheet) Sheet("操作", { sheet = false }, side = false,
                                        modifier = Modifier.testTag("primary:panel"), preferredWidth = 360.dp) {
                                        ActionButton("第一项", {}, Modifier.fillMaxWidth().focusTarget("primary:first"), primary = true)
                                        ActionButton("最后一项", {}, Modifier.fillMaxWidth().focusTarget("primary:last"), primary = true)
                                    } else ConfirmDialog("确认操作", { sheet = false }, {}, confirmInitiallyFocused = true)
                                }
                            }
                        }
                    }
                }
            }
            compose.onNodeWithTag("primary:action").assertIsDisplayed()
            if (tv) focus("primary:idle")
            verify()
        } finally { scenario.close() }
    }

    // Capture the parent, not the button's measured slot, so out-of-slot drawing is tested too.
    private fun primaryWhiteBounds(tag: String, red: Int = 255, screen: String = "primary:screen"): androidx.compose.ui.geometry.Rect {
        val root = compose.onNodeWithTag(screen)
        val origin = root.fetchSemanticsNode().boundsInRoot.topLeft
        val slot = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.translate(-origin)
        val image = root.captureToImage().asAndroidBitmap()
        fun matches(x: Int, y: Int): Boolean {
            val pixel = image.getPixel(x, y)
            return kotlin.math.abs(android.graphics.Color.red(pixel) - red) <= 2 &&
                kotlin.math.abs(android.graphics.Color.green(pixel) - red) <= 2
        }
        val dx = (slot.width * .04f + 2).toInt()
        val dy = (slot.height * .04f + 2).toInt()
        val xs = (maxOf(0, slot.left.toInt() - dx)..minOf(image.width - 1, slot.right.toInt() + dx))
            .filter { matches(it, slot.center.y.toInt()) }
        val ys = (maxOf(0, slot.top.toInt() - dy)..minOf(image.height - 1, slot.bottom.toInt() + dy))
            .filter { matches(slot.center.x.toInt(), it) }
        assertTrue("Solid surface visible on $tag", xs.isNotEmpty() && ys.isNotEmpty())
        return androidx.compose.ui.geometry.Rect(xs.min().toFloat(), ys.min().toFloat(), xs.max() + 1f, ys.max() + 1f)
    }

    private fun assertScaled(idle: androidx.compose.ui.geometry.Rect, focused: androidx.compose.ui.geometry.Rect) {
        assertEquals(idle.width * 1.06f, focused.width, 2f)
        assertEquals(idle.height * 1.06f, focused.height, 2f)
        assertEquals(idle.center.x, focused.center.x, 1f)
        assertEquals(idle.center.y, focused.center.y, 1f)
    }

    @Test fun rectangularCircularAndEntryPrimariesScaleDrawingNotMeasuredSlots() = withPrimaryStates {
        val keys = listOf("primary:action", "primary:circle", "primary:entry")
        val sizes = keys.associateWith { compose.onNodeWithTag(it).fetchSemanticsNode().layoutInfo.let { it.width to it.height } }
        val neighbor = compose.onNodeWithTag("primary:idle").fetchSemanticsNode().boundsInRoot
        keys.forEach { key ->
            val white = primaryWhiteBounds(key)
            assertPrimaryTop(key, 255)
            assertPrimaryContent(key)
            focus(key)
            assertPrimaryTop(key, 255)
            assertPrimaryContent(key)
            assertScaled(white, primaryWhiteBounds(key))
            assertEquals(sizes[key], compose.onNodeWithTag(key).fetchSemanticsNode().layoutInfo.let { it.width to it.height })
            assertEquals(neighbor, compose.onNodeWithTag("primary:idle").fetchSemanticsNode().boundsInRoot)
            focus("primary:idle")
            assertPrimaryTop(key, 255)
            assertEquals(white, primaryWhiteBounds(key))
        }
        // Disabled and loading buttons retain their primary identity and inert TV focus slot.
        listOf("primary:disabled", "primary:busy").forEach { key ->
            assertPrimaryTop(key, 115)
            val white = primaryWhiteBounds(key, 115)
            focus(key)
            assertPrimaryTop(key, 115)
            assertScaled(white, primaryWhiteBounds(key, 115))
            compose.onNodeWithTag(key).assertIsNotEnabled().performKeyInput { pressKey(Key.DirectionCenter) }
            compose.onNodeWithText("确认操作").assertDoesNotExist()
            focus("primary:idle")
        }
    }

    @Test fun primaryDialogDeactivatesBackgroundScaleAndRestoresItOnReturn() = withPrimaryStates {
        val idle = primaryWhiteBounds("primary:action")
        focus("primary:action")
        assertScaled(idle, primaryWhiteBounds("primary:action"))
        val textSize = compose.onNodeWithText("主操作", true).fetchSemanticsNode().boundsInRoot.width
        compose.onNodeWithTag("primary:action").performClick()
        focus("confirm:cancel")
        val confirmText = compose.onNodeWithText("确认", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        focus("confirm:confirm")
        assertEquals(confirmText.width * 1.06f, compose.onNodeWithText("确认", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.width, 1f)
        assertEquals(confirmText.center.x, compose.onNodeWithText("确认", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x, 1f)
        assertPrimaryTop("confirm:confirm", 255)
        assertPrimaryContent("confirm:confirm")
        assertPrimaryTop("primary:action", 255)
        assertPrimaryContent("primary:action")
        assertEquals(textSize / 1.06f, compose.onNodeWithText("主操作", true).fetchSemanticsNode().boundsInRoot.width, 1f)
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.waitUntil(5000) {
            compose.onAllNodes(hasTestTag("primary:action") and isFocused()).fetchSemanticsNodes().isNotEmpty()
        }
        assertScaled(idle, primaryWhiteBounds("primary:action"))
    }

    @Test fun primaryWithoutAnimationsScalesOnLightBackgroundAndLargeFonts() = withPrimaryStates(motionScale = 0f,
        lightBackground = true, fontScale = 2f) {
        val idle = primaryWhiteBounds("primary:action")
        assertPrimaryTop("primary:action", 255)
        focus("primary:action")
        assertPrimaryTop("primary:action", 255)
        assertPrimaryContent("primary:action")
        assertScaled(idle, primaryWhiteBounds("primary:action"))
        focus("primary:circle")
        assertPrimaryTop("primary:circle", 255)
        assertPrimaryContent("primary:circle")
        assertPrimaryTop("primary:action", 255)
        val entry = primaryWhiteBounds("primary:entry")
        focus("primary:entry")
        assertScaled(entry, primaryWhiteBounds("primary:entry"))
        assertPrimaryContent("primary:entry")
    }

    @Test fun rapidPrimaryFocusReversalNeverOvershootsOrMovesNeighbors() = withPrimaryStates {
        val idle = compose.onNodeWithText("主操作", true).fetchSemanticsNode().boundsInRoot
        val neighbor = compose.onNodeWithTag("primary:idle").fetchSemanticsNode().boundsInRoot
        compose.mainClock.autoAdvance = false
        try {
            repeat(6) { turn ->
                focus(if (turn % 2 == 0) "primary:action" else "primary:idle")
                repeat(3) {
                    compose.mainClock.advanceTimeByFrame()
                    val text = compose.onNodeWithText("主操作", true).fetchSemanticsNode().boundsInRoot
                    assertTrue(text.width >= idle.width - .1f && text.width <= idle.width * 1.06f + .1f)
                    assertEquals(idle.center.x, text.center.x, 1f)
                    assertEquals(idle.center.y, text.center.y, 1f)
                    assertEquals(neighbor, compose.onNodeWithTag("primary:idle").fetchSemanticsNode().boundsInRoot)
                }
            }
            compose.mainClock.advanceTimeBy(160)
            assertEquals(idle, compose.onNodeWithText("主操作", true).fetchSemanticsNode().boundsInRoot)
        } finally { compose.mainClock.autoAdvance = true }
    }

    @Test fun mobileTouchDoesNotSimulatePrimaryFocusButKeyboardCanFocus() = withPrimaryStates(tv = false) {
        val idle = primaryWhiteBounds("primary:entry")
        assertPrimaryTop("primary:entry", 255)
        compose.onNodeWithTag("primary:entry").performTouchInput { click() }
        compose.onNodeWithTag("primary:entry").assertIsNotFocused()
        assertPrimaryTop("primary:entry", 255)
        assertEquals(idle, primaryWhiteBounds("primary:entry"))
        focus("primary:entry")
        assertPrimaryTop("primary:entry", 255)
        assertPrimaryContent("primary:entry")
        assertScaled(idle, primaryWhiteBounds("primary:entry"))
    }

    @Test fun primaryPressDimsWhiteWithoutAdditionalScale() = withPrimaryStates {
        focus("primary:entry")
        val bounds = compose.onNodeWithTag("primary:entry").fetchSemanticsNode().boundsInRoot
        val press = PressInteraction.Press(androidx.compose.ui.geometry.Offset.Zero)
        compose.runOnIdle { assertTrue(interactions.tryEmit(press)) }
        assertPrimaryTop("primary:entry", 235)
        assertEquals(bounds, compose.onNodeWithTag("primary:entry").fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { interactions.tryEmit(PressInteraction.Release(press)) }
        assertPrimaryTop("primary:entry", 255)
        assertEquals(bounds, compose.onNodeWithTag("primary:entry").fetchSemanticsNode().boundsInRoot)
    }

    @Test fun narrowLargeFontSheetKeepsFirstAndLastPrimaryDrawingUnclipped() = withPrimaryStates(fontScale = 2f,
        scrollSheet = true) {
        focus("primary:action")
        compose.onNodeWithTag("primary:action").performClick()
        listOf("primary:first", "primary:last").forEach { key ->
            focus("sheet:close")
            val idle = primaryWhiteBounds(key, screen = "primary:panel")
            focus(key)
            assertScaled(idle, primaryWhiteBounds(key, screen = "primary:panel"))
            assertPrimaryTop(key, 255)
        }
    }

    @Test fun disabledTvChoiceRemainsFocusableWithoutActivation() = withStates {
        focus("states:disabled")
        compose.onNodeWithTag("states:disabled").assertIsNotEnabled()
            .performKeyInput { pressKey(Key.DirectionCenter) }
        compose.onNodeWithTag("states:selected").assertIsSelected()
        compose.onNodeWithTag("states:disabled").assertIsNotSelected()
    }

    @Test fun focusPressAndSelectionDoNotMoveControlBounds() = withStates {
        val keys = listOf("states:idle", "states:selected", "states:press",
            "states:tab", "states:tab-selected", "states:icon", "states:input")
        val bounds = keys.associateWith { compose.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot }
        keys.forEach { key ->
            focus(key)
            assertEquals(bounds[key], compose.onNodeWithTag(key).fetchSemanticsNode().boundsInRoot)
        }
        focus("states:press")
        val press = PressInteraction.Press(androidx.compose.ui.geometry.Offset.Zero)
        compose.runOnIdle { assertTrue(interactions.tryEmit(press)) }
        assertEquals(bounds["states:press"], compose.onNodeWithTag("states:press").fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { interactions.tryEmit(PressInteraction.Release(press)) }
    }

    @Test fun mobileSelectionUsesSameSemanticsAndKeepsKeyboardFocusIndependent() = withStates(tv = false) {
        focus("states:idle")
        compose.onNodeWithTag("states:selected").assertIsSelected()
        assertEquals(0, green(pixels("states:idle")))
        assertEquals(0, green(pixels("states:selected")))
        assertTrue(white(pixels("states:selected")) > 100)
        focus("states:selected")
        compose.onNodeWithTag("states:selected").assertIsSelected()
    }

    @Test fun dialogHidesUnderlyingWindowFocusWithoutErasingSelection() = withStates {
        focus("states:dialog")
        val before = white(pixels("states:dialog"))
        compose.onNodeWithTag("states:dialog").performClick()
        compose.onNodeWithTag("states:choice").assertIsDisplayed()
        compose.waitUntil(5000) {
            compose.onAllNodes(hasTestTag("states:choice") and isFocused()).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(before > white(pixels("states:dialog")) + 100)
        compose.onNodeWithTag("states:selected").assertIsSelected()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
    }
}
