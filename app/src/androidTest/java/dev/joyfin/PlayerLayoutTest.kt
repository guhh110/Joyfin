package dev.joyfin

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.joyfin.data.Media
import dev.joyfin.data.PlayerToolbarAction
import dev.joyfin.data.PlayerToolbarPreferences
import dev.joyfin.playback.*
import dev.joyfin.ui.device.DeviceLayout
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.features.player.PlayerRoute
import dev.joyfin.ui.features.player.components.PlayerPanel
import dev.joyfin.ui.theme.BoundlessTheme
import org.junit.Rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.rules.TestName
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PlayerLayoutTest {
    @get:Rule val compose = createEmptyComposeRule()
    @get:Rule val testName = TestName()

    private val fixture = PlayerUiState(title = "漫长的海岸线与港湾", subtitle = "第 1 集",
        durationMs = 600_000, positionMs = 120_000, canSeek = true,
        method = "Transcode", playbackNotice = "已自动兼容转换", hasRenderedFrame = true,
        episodes = listOf(Media("episode", "港湾", "Episode")),
        nextItem = Media("next", "远方", "Episode"),
        navigation = PlaybackNavigationState(canConfigure = true,
            chapters = listOf(ChapterChoice(0, "开始"))))

    private fun actions(toggle: () -> Unit = {}, speed: (Float) -> Unit = {},
        toolbar: (PlayerToolbarPreferences) -> Unit = {},
        preview: SeekPreviewActions = SeekPreviewActions({}, {}, {}, {}, {}, {})) = PlayerActions(
        toggle = toggle, preview = preview, seek = {}, selectEpisode = {}, selectSeason = {},
        selectAudio = {}, selectSubtitle = {}, selectBitrate = {}, speed = speed, selectVersion = {},
        compatible = {}, selectCompatibility = {}, retry = {}, cancelNext = {}, nextNow = {}, close = {},
        setToolbarPreferences = toolbar)

    private fun withPlayer(tv: Boolean = false, initial: PlayerUiState = fixture,
        panel: PlayerPanel? = null, fontScale: Float = 1f, widthDp: Int = 960,
        background: Color = Color.Black, verify: () -> Unit) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                activity.setContent {
                    var state by remember { mutableStateOf(initial) }
                    val scope = rememberCoroutineScope()
                    val seek = remember {
                        SeekPreviewController(scope,
                            { SeekEnvironment(state.positionMs, state.durationMs, state.canSeek && !state.loading && state.error == null) },
                            { state = state.copy(seekPreview = it) },
                            { state = state.copy(positionMs = it) })
                    }
                    DisposableEffect(seek) { onDispose { seek.cancel() } }
                    BoundlessTheme {
                        val density = LocalDensity.current
                        CompositionLocalProvider(LocalDeviceLayout provides DeviceLayout(tv, 960),
                            LocalDensity provides Density(density.density, fontScale)) {
                            val input = LocalInputModeManager.current
                            LaunchedEffect(tv) { input.requestInputMode(if (tv) InputMode.Keyboard else InputMode.Touch) }
                            Box(Modifier.width(widthDp.dp).fillMaxHeight().background(background)) {
                            PlayerRoute(state, actions(preview = seek.actions, toggle = { state = state.copy(playing = !state.playing) },
                                speed = { state = state.copy(speed = it) },
                                toolbar = { state = state.copy(toolbar = it) }), initialPanel = panel)
                            }
                        }
                    }
                }
            }
            verify()
            compose.waitForIdle()
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val directory = File(instrumentation.targetContext.filesDir, "player-layout").apply { mkdirs() }
            File(directory, "${testName.methodName}.png").outputStream().use {
                instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally { scenario.close() }
    }

    private fun assertArtworkCopy(tag: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true)
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val style = layouts.single().layoutInput.style
        assertTrue("$tag uses opaque light text", style.color.alpha == 1f && style.color.red > .85f)
        assertTrue("$tag shares the homepage shadow", style.shadow!!.color.alpha >= .8f &&
            style.shadow!!.offset.y > 0f && style.shadow!!.blurRadius <= 6f)
        val pixels = node.captureToImage().asAndroidBitmap()
        var light = 0
        var dark = 0
        for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
            val pixel = pixels.getPixel(x, y)
            if (android.graphics.Color.red(pixel) > 220) light++
            if (android.graphics.Color.red(pixel) < 70) dark++
        }
        assertTrue("$tag has visible light strokes", light > 5)
        assertTrue("$tag has dark separation on bright video", dark > 5)
    }

    private fun verifyContrastCopy() {
        listOf("player:title", "player:clock", "player:position", "player:duration")
            .forEach(::assertArtworkCopy)
        compose.onNodeWithTag("player:speed").performSemanticsAction(SemanticsActions.RequestFocus)
        assertArtworkCopy("player:toolbar-name")
    }

    @Test fun playerTextRemainsClearOnPureWhiteVideo() = withPlayer(tv = true,
        background = Color.White) { verifyContrastCopy() }

    @Test fun playerTextRemainsClearOnPureBlackVideo() = withPlayer(tv = true,
        background = Color.Black) { verifyContrastCopy() }

    @Test fun mobileControlsAreIconsWithoutTechnicalText() = withPlayer {
        listOf("已暂停", "转码播放", "原画", "已自动兼容转换", "字幕", "倍速", "更多")
            .forEach { compose.onNodeWithText(it).assertDoesNotExist() }
        compose.onNodeWithTag("player:settings").assertDoesNotExist()
        compose.onNodeWithContentDescription("字幕：关闭").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithContentDescription("倍速：1×").assertIsDisplayed()
        compose.onNodeWithTag("player:toggle").performClick()
        compose.onNodeWithContentDescription("暂停").assertIsDisplayed()
    }

    @Test fun mobileLongPressShowsNameWithoutActivatingAction() = withPlayer {
        compose.onNodeWithTag("player:speed").performTouchInput { longClick() }
        compose.onNodeWithText("倍速").assertIsDisplayed()
        compose.onNodeWithTag("player:speed").assertIsNotFocused()
        assertTrue("Touch name reveal does not add a focus outline", shortcutPixel("player:speed", top = true) < 80)
        compose.onNodeWithTag("player-choice:Speed:1.5").assertDoesNotExist()
        compose.onNodeWithTag("player:speed").performClick()
        compose.onNodeWithTag("player-choice:Speed:1.5").performClick()
        compose.onNodeWithContentDescription("倍速：1.5×").assertIsDisplayed()
    }

    @Test fun tvFocusShowsOnlyTheFocusedShortcutName() = withPlayer(tv = true) {
        compose.onNodeWithTag("player:speed").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithText("倍速").assertIsDisplayed()
        compose.onNodeWithText("字幕").assertDoesNotExist()
        compose.onNodeWithTag("player:subtitle").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithText("字幕").assertIsDisplayed()
        compose.onNodeWithText("倍速").assertDoesNotExist()
    }

    private fun shortcutIconBounds(key: String) = compose.onNode(
        hasTestTag("player:chrome-icon") and hasAnyAncestor(hasTestTag(key)),
        useUnmergedTree = true,
    ).fetchSemanticsNode().boundsInRoot

    private fun shortcutPixel(key: String, top: Boolean): Int {
        val bitmap = compose.onNodeWithTag(key).captureToImage().asAndroidBitmap()
        return android.graphics.Color.red(bitmap.getPixel(bitmap.width / 2,
            if (top) 1 else bitmap.height - 12))
    }

    @Test fun selectedPlayerShortcutKeepsItsFillWhenFocusMoves() = withPlayer(tv = true,
        initial = fixture.copy(toolbar = PlayerToolbarPreferences(listOf(PlayerToolbarAction.MARK_INTRO)),
            navigation = fixture.navigation.copy(preferences = fixture.navigation.preferences.copy(introEndMs = 30_000)))) {
        compose.onNodeWithTag("player:more").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:mark-intro").assertIsSelected()
        val fill = shortcutPixel("player:mark-intro", top = false)
        val slotCenter = (compose.onNodeWithTag("player:mark-intro").fetchSemanticsNode().boundsInRoot.width / 2).toInt()
        assertTrue("Selected marker has no outline without focus", shortcutPixel("player:mark-intro", top = true) < 180)
        compose.onNodeWithTag("player:mark-intro").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:mark-intro").assertIsFocused().assertIsSelected()
        assertTrue("Selected marker also has a focus outline", shortcutPixel("player:mark-intro", top = true) > 180)
        // Sample the same icon-slot location: expanded-name pixels must not enter the fill assertion.
        val bitmap = compose.onNodeWithTag("player:mark-intro").captureToImage().asAndroidBitmap()
        assertEquals(fill, android.graphics.Color.red(bitmap.getPixel(slotCenter, bitmap.height - 12)))
        compose.onNodeWithTag("player:more").performSemanticsAction(SemanticsActions.RequestFocus)
        assertEquals(fill, shortcutPixel("player:mark-intro", top = false))
    }

    @Test fun tvShortcutIconDoesNotMoveWhenFocusHintAppears() = withPlayer(tv = true) {
        compose.onNodeWithTag("player:more").performSemanticsAction(SemanticsActions.RequestFocus)
        val button = compose.onNodeWithTag("player:speed").fetchSemanticsNode().boundsInRoot
        val icon = shortcutIconBounds("player:speed")
        repeat(3) {
            compose.onNodeWithTag("player:speed").performSemanticsAction(SemanticsActions.RequestFocus)
            compose.onNodeWithText("倍速").assertIsDisplayed()
            val expanded = compose.onNodeWithTag("player:speed").fetchSemanticsNode().boundsInRoot
            assertTrue(expanded.width > button.width)
            assertEquals(button.left, expanded.left)
            assertEquals(button.height, expanded.height)
            assertEquals(icon, shortcutIconBounds("player:speed"))
            compose.onNodeWithTag("player:more").performSemanticsAction(SemanticsActions.RequestFocus)
            assertEquals(icon, shortcutIconBounds("player:speed"))
        }
    }

    @Test fun mobileShortcutIconDoesNotMoveWhenLongPressHintAppears() = withPlayer {
        val icon = shortcutIconBounds("player:speed")
        compose.onNodeWithTag("player:speed").performTouchInput { longClick() }
        compose.onNodeWithText("倍速").assertIsDisplayed()
        assertEquals(icon, shortcutIconBounds("player:speed"))
    }

    @Test fun disabledShortcutCanExpandOnTvButCannotExecute() = withPlayer(tv = true,
        initial = fixture.copy(nextItem = null, toolbar = PlayerToolbarPreferences(listOf(PlayerToolbarAction.NEXT)))) {
        compose.onNodeWithTag("player:next").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:next").assertIsFocused().assertIsNotEnabled()
            .performKeyInput { pressKey(Key.DirectionCenter) }
        compose.onNodeWithText("下一集").assertIsDisplayed()
        assertTrue("Disabled TV slot retains a visible outline", shortcutPixel("player:next", top = true) > 180)
        compose.onNodeWithTag("player:more").assertIsDisplayed()
    }

    @Test fun narrowTvToolbarKeepsExpandedEdgeItemAndMoreReachable() = withPlayer(tv = true, widthDp = 460,
        fontScale = 2f, initial = fixture.copy(toolbar = PlayerToolbarPreferences(PlayerToolbarAction.entries.toList()))) {
        compose.onNodeWithTag("player:undo-mark").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:undo-mark").assertIsDisplayed().assertIsFocused()
        compose.onNodeWithTag("player:more").assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.RequestFocus)
        val more = compose.onNodeWithTag("player:more").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val icon = shortcutIconBounds("player:more")
        assertTrue(more.right <= 920f)
        assertEquals(more.right - 48f, icon.center.x, 1f)
        compose.onNodeWithTag("player:more").performClick()
        compose.onNodeWithTag("player:settings-quality").assertIsDisplayed()
    }

    @Test fun legacySettingsEntryUsesUnifiedMenuAndRestoresTvFocus() = withPlayer(tv = true, panel = PlayerPanel.Settings) {
        compose.onNodeWithTag("player:settings-quality").assertIsDisplayed()
        compose.onNodeWithTag("player:settings-speed").performScrollTo().performClick()
        compose.onNodeWithTag("player-choice:Speed:1.0").assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.waitForIdle()
        compose.waitUntil(5000) {
            compose.onAllNodes(hasTestTag("player:settings-speed") and isFocused()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertUnifiedMenu() {
        listOf("画质", "字幕", "音轨", "倍速", "画面缩放", "选集", "下一集", "章节", "音频输出", "片头与片尾",
            "媒体版本", "播放方式", "自定义控制栏", "播放诊断")
            .forEach { compose.onAllNodesWithText(it).assertCountEquals(1) }
        compose.onNodeWithText("全部播放设置").assertDoesNotExist()
        compose.onNodeWithText("高级设置").assertDoesNotExist()
    }

    @Test fun unifiedMenuWorksWithEmptyToolbar() = withPlayer(
        initial = fixture.copy(toolbar = PlayerToolbarPreferences(emptyList())), panel = PlayerPanel.More) { assertUnifiedMenu() }

    @Test fun unifiedMenuWorksWithAllActionsPinned() = withPlayer(
        initial = fixture.copy(toolbar = PlayerToolbarPreferences(PlayerToolbarAction.entries.toList())),
        panel = PlayerPanel.More) { assertUnifiedMenu() }

    @Test fun movieMenuHidesInapplicableEpisodeAndChapterActions() = withPlayer(
        initial = fixture.copy(episodes = emptyList(), nextItem = null, navigation = PlaybackNavigationState()),
        panel = PlayerPanel.More) {
        listOf("选集", "下一集", "章节").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test fun technicalNoticesRemainAvailableInDiagnostics() = withPlayer(panel = PlayerPanel.Diagnostics) {
        compose.onNodeWithText("已自动兼容转换").assertIsDisplayed()
    }

    @Test fun skipPanelContainsMarkingActions() = withPlayer(panel = PlayerPanel.Skip) {
        compose.onNodeWithTag("player:skip-mark-intro").assertIsEnabled()
        compose.onNodeWithTag("player:skip-mark-outro").assertIsEnabled()
        compose.onNodeWithTag("player:settings-undo-mark").assertIsNotEnabled()
    }

    @Test fun loadingKeepsAccessibleDisabledControls() = withPlayer(initial = fixture.copy(loading = true)) {
        compose.onNodeWithContentDescription("正在加载").assertIsNotEnabled()
        compose.onNodeWithTag("player:loading", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun tvSeekPreviewCanBeCancelledAndConfirmed() = withPlayer(tv = true) {
        compose.onNodeWithTag("player:progress").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:progress").performKeyInput { keyDown(Key.DirectionRight) }
        compose.onNodeWithTag("seek:target", useUnmergedTree = true).assertTextEquals("02:10")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag("player:progress").performKeyInput { keyUp(Key.DirectionRight) }
        compose.onNodeWithText("02:00").assertExists()
        compose.onNodeWithTag("player:progress").performKeyInput { keyDown(Key.DirectionRight); pressKey(Key.DirectionCenter); keyUp(Key.DirectionRight) }
        compose.onNodeWithText("02:10").assertExists()
    }

    @Test fun mobileSkipButtonCommitsImmediatelyAndLeavesPlaybackPaused() = withPlayer {
        compose.onNodeWithTag("player:forward").performTouchInput { click() }
        compose.onNodeWithTag("seek:target", useUnmergedTree = true).assertTextEquals("02:10")
        compose.onNodeWithTag("seek:delta", useUnmergedTree = true).assertTextEquals("+10s")
        compose.onNodeWithContentDescription("继续播放").assertIsDisplayed()
        compose.onNodeWithTag("seek-preview").assertContentDescriptionEquals("已跳转，02:10，前进 10 秒")
        compose.onNodeWithText("松手跳转").assertDoesNotExist()
        compose.onNodeWithText("已跳转").assertDoesNotExist()
        compose.waitUntil(3000) { compose.onAllNodesWithTag("seek-preview").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("player:position").assertTextEquals("02:10")
    }

    @Test fun tvReleasedPreviewCanConfirmWithoutTogglingFocusedPlayButton() = withPlayer(tv = true) {
        compose.onNodeWithTag("player:forward").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:forward").performKeyInput { pressKey(Key.DirectionCenter) }
        compose.onNodeWithTag("seek:target", useUnmergedTree = true).assertTextEquals("02:10")
        compose.onNodeWithTag("player:toggle").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:toggle").performKeyInput { pressKey(Key.DirectionCenter) }
        compose.onNodeWithContentDescription("继续播放").assertIsDisplayed()
        compose.onNodeWithTag("seek-preview").assertContentDescriptionEquals("已跳转，02:10，前进 10 秒")
    }

    @Test fun tvPreviewAtControlsDoesNotMoveTransportOrProgressAndHasNoTutorial() = withPlayer(tv = true) {
        val toggle = compose.onNodeWithTag("player:toggle").fetchSemanticsNode().boundsInRoot
        val progress = compose.onNodeWithTag("player:progress").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("player:progress").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:progress").performKeyInput { keyDown(Key.DirectionRight) }
        val overlay = compose.onNodeWithTag("seek-preview").fetchSemanticsNode().boundsInRoot
        assertTrue(overlay.top >= toggle.bottom)
        assertTrue(overlay.bottom <= progress.top)
        assertEquals(progress, compose.onNodeWithTag("player:progress").fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithText("停止操作 1 秒后跳转 · 返回取消").assertDoesNotExist()
        compose.onNodeWithTag("player:progress").performKeyInput { keyUp(Key.DirectionRight) }
    }

    @Test fun narrowLargeFontPreviewDoesNotOverlapDurationOrLeaveScreen() = withPlayer(fontScale = 2f, widthDp = 360,
        initial = fixture.copy(durationMs = 36_000_000, positionMs = 7_200_000)) {
        val progress = compose.onNodeWithTag("player:progress").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("player:forward").performClick()
        val overlay = compose.onNodeWithTag("seek-preview").fetchSemanticsNode().boundsInRoot
        val duration = compose.onNodeWithTag("player:duration").fetchSemanticsNode().boundsInRoot
        assertTrue(overlay.left >= 0)
        assertTrue(overlay.right <= duration.left)
        compose.onNodeWithTag("seek:target", useUnmergedTree = true).assertTextEquals("2:00:10").assertIsDisplayed()
        compose.onNodeWithTag("seek:delta", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(progress, compose.onNodeWithTag("player:progress").fetchSemanticsNode().boundsInRoot)
    }

    @Test fun mobileDoubleTapSkipsImmediatelyWithoutShowingControlTutorial() = withPlayer {
        compose.onNodeWithTag("player:surface").performTouchInput {
            doubleClick(androidx.compose.ui.geometry.Offset(width * .8f, height * .3f))
        }
        compose.onNodeWithTag("seek:target", useUnmergedTree = true).assertTextEquals("02:10")
        compose.onNodeWithTag("seek-preview").assertContentDescriptionEquals("已跳转，02:10，前进 10 秒")
        compose.onNodeWithContentDescription("继续播放").assertIsDisplayed()
    }

    @Test fun tvHoldReleaseAutomaticallyCommitsWithoutConfirmation() = withPlayer(tv = true) {
        compose.onNodeWithTag("player:progress").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:progress").performKeyInput { keyDown(Key.DirectionRight) }
        compose.onNodeWithTag("seek:target", useUnmergedTree = true).assertTextEquals("02:10")
        // Controller repeat delays run on the activity dispatcher, not the Compose clock.
        compose.waitUntil(3000) {
            compose.onAllNodesWithTag("seek:delta", useUnmergedTree = true).fetchSemanticsNodes()
                .any { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text].first().text != "+10s" }
        }
        compose.onNodeWithTag("player:progress").performKeyInput { keyUp(Key.DirectionRight) }
        compose.waitUntil(3000) { compose.onAllNodesWithTag("seek-preview").fetchSemanticsNodes().isEmpty() }
        val text = compose.onNodeWithTag("player:position").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text].first().text
        assertTrue(text != "02:00" && text != "02:10")
        compose.onNodeWithContentDescription("继续播放").assertIsDisplayed()
    }

    @Test fun hiddenControlsKeepSeekFeedbackAtBottomWithoutStealingFocus() = withPlayer(tv = true,
        initial = fixture.copy(playing = true)) {
        compose.mainClock.advanceTimeBy(5000)
        compose.onNodeWithTag("player:toggle").assertDoesNotExist()
        compose.onNodeWithTag("player:surface").performKeyInput { keyDown(Key.DirectionRight) }
        val overlay = compose.onNodeWithTag("seek-preview").fetchSemanticsNode().boundsInRoot
        val screen = compose.onNodeWithTag("player:surface").fetchSemanticsNode().boundsInRoot
        assertTrue(overlay.top > screen.height * .7f)
        assertTrue(overlay.bottom < screen.bottom)
        compose.onNodeWithTag("player:surface").assertIsFocused()
        compose.onNodeWithTag("player:toggle").assertDoesNotExist()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag("player:surface").performKeyInput { keyUp(Key.DirectionRight) }
        compose.onNodeWithTag("seek-preview").assertDoesNotExist()
    }

    @Test fun mobileTimelineDragCommitsPosition() = withPlayer {
        compose.onNodeWithTag("player:progress").performTouchInput { swipe(centerLeft, centerRight) }
        compose.onNodeWithText("02:00").assertDoesNotExist()
    }

    @Test fun lockedMobileControlsCanBeRevealedAndUnlocked() = withPlayer {
        compose.onNodeWithContentDescription("锁定屏幕").performClick()
        compose.onNodeWithTag("player:speed").assertDoesNotExist()
        compose.onNodeWithContentDescription("解锁屏幕").performClick()
        compose.onNodeWithTag("player:speed").assertIsDisplayed()
    }

    @Test fun largeFontAndAllPinnedActionsKeepMoreReachable() = withPlayer(fontScale = 2f,
        initial = fixture.copy(title = "漫长的海岸线与港湾".repeat(8), toolbar = PlayerToolbarPreferences(PlayerToolbarAction.entries.toList()))) {
        compose.onNodeWithTag("player:more").assertIsDisplayed().performClick()
        compose.onNodeWithTag("player:settings-diagnostics").performScrollTo().assertIsDisplayed()
    }

    @Test fun playbackErrorKeepsRecoveryActions() = withPlayer(initial = fixture.copy(error = "暂时无法播放")) {
        compose.onNodeWithText("重试播放").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("兼容转码").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("播放诊断").assertIsDisplayed().assertHasClickAction()
    }

    @Test fun toolbarReorderAndUnpinKeepTvFocusInEditedGroup() = withPlayer(tv = true, panel = PlayerPanel.Toolbar) {
        compose.onNodeWithTag("player:toolbar:SPEED:before").performClick()
        compose.onNodeWithContentDescription("倍速，第 1 项，点击移入更多").assertExists()
        compose.onNodeWithTag("player:toolbar:SPEED:toggle").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("player:toolbar:SPEED:toggle").performClick()
        compose.onNodeWithTag("player:toolbar:SUBTITLE:toggle").assertIsFocused()
        compose.onNodeWithContentDescription("倍速，点击固定到控制栏").assertExists()
    }

    @Test fun toolbarResetRestoresDefaultPinnedActions() = withPlayer(
        initial = fixture.copy(toolbar = PlayerToolbarPreferences(emptyList())), panel = PlayerPanel.Toolbar) {
        compose.onNodeWithTag("player:toolbar-reset").performScrollTo().performClick()
        compose.onNodeWithContentDescription("字幕，第 1 项，点击移入更多").assertExists()
        compose.onNodeWithContentDescription("倍速，第 2 项，点击移入更多").assertExists()
        compose.onNodeWithContentDescription("选集，第 3 项，点击移入更多").assertExists()
    }

    @Test fun controlsAutoHideDuringUninterruptedPlayback() = withPlayer(initial = fixture.copy(playing = true)) {
        compose.mainClock.advanceTimeBy(5000)
        compose.onNodeWithTag("player:speed").assertDoesNotExist()
    }

    @Test fun flattenedSettingsReturnDirectlyToMoreWithTvFocus() = withPlayer(tv = true, panel = PlayerPanel.More) {
        val destinations = listOf(
            "playback-mode" to "player-choice:PlaybackMode:false",
            "toolbar" to "player:toolbar:SUBTITLE:toggle",
            "versions" to "sheet:close",
            "diagnostics" to "diagnostics:copy",
        )
        destinations.forEach { (suffix, destination) ->
            compose.onNodeWithTag("player:settings-$suffix").performScrollTo().performClick()
            compose.onNodeWithTag(destination).assertIsDisplayed()
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
            compose.waitUntil(5000) {
                compose.onAllNodes(hasTestTag("player:settings-$suffix") and isFocused()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("高级设置").assertDoesNotExist()
        }
    }
}
