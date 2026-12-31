package com.guhh.joyfin

import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Credentials are instrumentation arguments, never packaged as fixtures. */
class JellyfinIntegrationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun activate(text: String) {
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.waitForIdle()
    }

    private fun activateDescription(text: String) {
        compose.onNodeWithContentDescription(text).performSemanticsAction(
            SemanticsActions.OnClick
        ) {
            it()
        }
        compose.waitForIdle()
    }

    private fun back() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitForIdle()
    }

    @Before
    fun connect() {
        if (compose.onAllNodesWithText("连接服务器").fetchSemanticsNodes().isNotEmpty()) {
            val args = InstrumentationRegistry.getArguments()
            compose
                .onNodeWithContentDescription("用户名")
                .performTextInput(args.getString("jellyfinUser") ?: "guhh")
            compose
                .onNodeWithContentDescription("密码")
                .performTextInput(
                    requireNotNull(args.getString("jellyfinPassword")) {
                        "Pass jellyfinPassword instrumentation argument"
                    }
                )
            activate("连接服务器")
        }
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("电影").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun searchSettingsAndNavigation() {
        compose.waitUntil(30000) {
            compose.onAllNodesWithText("正在加载...").fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodesWithText("继续观看").fetchSemanticsNodes().isNotEmpty()
        }
        screenshot("home")
        activate("电影")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("全部").fetchSemanticsNodes().isNotEmpty()
        }
        activate("未看")
        compose.waitUntil(20000) {
            compose.onAllNodesWithTag("library-grid").fetchSemanticsNodes().isNotEmpty()
        }
        screenshot("library")
        activate("国漫")
        activate("电影")
        compose.onNodeWithText("未看").assertIsSelected()
        activateDescription("搜索")
        compose.onNodeWithContentDescription("搜索电影、剧集").performTextInput("阿甘")
        activateDescription("搜索作品")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("阿甘正传").fetchSemanticsNodes().isNotEmpty()
        }
        screenshot("search")
        back()
        compose.onNodeWithContentDescription("搜索").assertIsFocused()
        activateDescription("设置")
        screenshot("settings")
        compose.onNodeWithText("自动播放下一集").assertIsFocused()
        val prior =
            compose
                .onNodeWithText("自动播放下一集")
                .fetchSemanticsNode()
                .config[SemanticsProperties.StateDescription]
        activate("自动播放下一集")
        compose.waitUntil(10000) {
            compose
                .onNodeWithText("自动播放下一集")
                .fetchSemanticsNode()
                .config[SemanticsProperties.StateDescription] != prior
        }
        back()
        compose.onNodeWithContentDescription("设置").assertIsFocused()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(20000) {
            compose.onAllNodesWithContentDescription("设置").fetchSemanticsNodes().isNotEmpty()
        }
        activateDescription("设置")
        compose
            .onNodeWithText("自动播放下一集")
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    if (prior == "开启") "关闭" else "开启",
                )
            )
        activate("自动播放下一集")
        compose.waitUntil(10000) {
            compose
                .onNodeWithText("自动播放下一集")
                .fetchSemanticsNode()
                .config[SemanticsProperties.StateDescription] == prior
        }
        back()
    }

    @Test
    fun seasonBrowsingAndRecreation() {
        activateDescription("搜索")
        compose.onNodeWithContentDescription("搜索电影、剧集").performTextInput("人生切割术")
        activateDescription("搜索作品")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("人生切割术").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(hasText("人生切割术") and !hasSetTextAction()).performSemanticsAction(
            SemanticsActions.OnClick
        ) {
            it()
        }
        compose.waitUntil(30000) {
            compose.onAllNodesWithContentDescription("选择季度").fetchSemanticsNodes().isNotEmpty()
        }
        screenshot("detail")
        activateDescription("选择季度")
        screenshot("seasons")
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitUntil(10000) {
            compose.onAllNodesWithText("第 2 季 · 剧集").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("选择季度").assertIsFocused()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(30000) {
            compose.onAllNodesWithText("第 2 季 · 剧集").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(hasClickAction() and hasText("人生切割术 S02E01")).performSemanticsAction(
            SemanticsActions.OnClick
        ) {
            it()
        }
        compose.waitUntil(30000) {
            compose.onAllNodesWithTag("player-runtime").fetchSemanticsNodes().isNotEmpty() &&
                runtime().contains("frame=true")
        }
        activateDescription("选集")
        activate("第 1 季")
        back()
        compose.onNodeWithText("人生切割术 · 第 2 季").assertIsDisplayed()
        activateDescription("选集")
        activate("第 1 季")
        compose
            .onNode(hasClickAction() and hasText("第 12 集 ·", substring = true))
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.waitUntil(30000) {
            compose.onAllNodesWithText("人生切割术 · 第 1 季").fetchSemanticsNodes().isNotEmpty() &&
                runtime().contains("frame=true")
        }
        activateDescription("下一集")
        compose.waitUntil(30000) {
            compose.onAllNodesWithText("人生切割术 · 第 2 季").fetchSemanticsNodes().isNotEmpty() &&
                runtime().contains("frame=true")
        }
        back()
        back()
    }

    @Test
    fun realAudioAndSubtitleTracks() {
        activateDescription("搜索")
        compose.onNodeWithContentDescription("搜索电影、剧集").performTextInput("双音轨测试")
        activateDescription("搜索作品")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("双音轨测试 (2025)").fetchSemanticsNodes().isNotEmpty()
        }
        activate("双音轨测试 (2025)")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("播放").fetchSemanticsNodes().isNotEmpty()
        }
        activate("播放")
        compose.waitUntil(30000) {
            compose.onAllNodesWithTag("player-runtime").fetchSemanticsNodes().isNotEmpty() &&
                runtime().contains("frame=true")
        }
        activateDescription("音轨")
        compose.onNodeWithTag("audio-track-1").performSemanticsAction(SemanticsActions.OnClick) {
            it()
        }
        compose.waitUntil(10000) { runtime().contains("audio=1") }
        activateDescription("字幕")
        compose.onNodeWithTag("subtitle-track-0").performSemanticsAction(SemanticsActions.OnClick) {
            it()
        }
        compose.waitUntil(10000) { !runtime().contains("subtitle=-1") }
        activateDescription("字幕")
        activate("关闭字幕")
        compose.waitUntil(10000) { runtime().contains("subtitle=-1") }
        back()
        back()
    }

    @Test
    fun hevc4kAndSilentVideoRender() {
        for ((query, title) in
            listOf("深夜放映" to "深夜放映 (2020)", "黄金三镖客" to "黄金三镖客", "无声之城" to "无声之城 (2026)")) {
            if (compose.onAllNodesWithContentDescription("搜索电影、剧集").fetchSemanticsNodes().isEmpty())
                activateDescription("搜索")
            compose.onNodeWithContentDescription("搜索电影、剧集").performTextReplacement(query)
            activateDescription("搜索作品")
            compose.waitUntil(20000) {
                compose
                    .onAllNodes(hasText(title) and !hasSetTextAction())
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            compose.onNode(hasText(title) and !hasSetTextAction()).performSemanticsAction(
                SemanticsActions.OnClick
            ) {
                it()
            }
            compose.waitUntil(20000) {
                compose.onAllNodesWithText("播放").fetchSemanticsNodes().isNotEmpty()
            }
            activate("播放")
            compose.waitUntil(45000) {
                compose.onAllNodesWithTag("player-runtime").fetchSemanticsNodes().isNotEmpty() &&
                    runtime().contains("frame=true")
            }
            back()
            back()
            back()
        }
    }

    @Test
    fun externalSubtitleAndResume() {
        activateDescription("搜索")
        compose.onNodeWithContentDescription("搜索电影、剧集").performTextInput("肖申克")
        activateDescription("搜索作品")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("肖申克的救赎").fetchSemanticsNodes().isNotEmpty()
        }
        activate("肖申克的救赎")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("播放").fetchSemanticsNodes().isNotEmpty()
        }
        activate("播放")
        compose.waitUntil(30000) {
            compose.onAllNodesWithTag("player-runtime").fetchSemanticsNodes().isNotEmpty() &&
                runtime().contains("frame=true")
        }
        activateDescription("暂停")
        repeat(72) { activateDescription("快退10秒") }
        compose.waitUntil(10000) { position() < 1000 }
        activateDescription("字幕")
        compose.onNodeWithTag("subtitle-track-1").performSemanticsAction(SemanticsActions.OnClick) {
            it()
        }
        activateDescription("暂停")
        compose.waitUntil(10000) {
            compose.onAllNodesWithText("Synthetic test subtitle").fetchSemanticsNodes().isNotEmpty()
        }
        screenshot("subtitle")
        activateDescription("字幕")
        compose.onNodeWithTag("subtitle-track-2").performSemanticsAction(SemanticsActions.OnClick) {
            it()
        }
        compose.waitUntil(10000) { runtime().contains("subtitle=2") }
        compose.waitUntil(10000) { position() in 2000..8000 }
        screenshot("jellyfin-ass")
        activateDescription("暂停")
        repeat(3) { activateDescription("快进10秒") }
        compose.waitUntil(10000) { position() >= 30000 }
        back()
        back()
        activate("播放")
        compose.waitUntil(30000) {
            compose.onAllNodesWithTag("player-runtime").fetchSemanticsNodes().isNotEmpty() &&
                runtime().contains("frame=true") &&
                position() >= 25000
        }
        back()
        back()
    }

    @Test
    fun realVideoCanStart() {
        activateDescription("搜索")
        compose.onNodeWithContentDescription("搜索电影、剧集").performTextInput("阿甘")
        activateDescription("搜索作品")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("阿甘正传").fetchSemanticsNodes().isNotEmpty()
        }
        activate("阿甘正传")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("播放").fetchSemanticsNodes().isNotEmpty()
        }
        activate("播放")
        compose.waitUntil(30000) {
            compose.onAllNodesWithTag("player-surface").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitUntil(30000) {
            compose.onAllNodesWithContentDescription("暂停").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("player-surface").assertIsDisplayed()
        compose.waitUntil(30000) { runtime().contains("frame=true") }
        screenshot("player")
        val before = position()
        compose.waitUntil(10000) { position() > before + 1500 }
        activateDescription("暂停")
        compose.onNodeWithText("Ⅱ  已暂停").assertIsDisplayed()
        // Resume position can persist between runs. Reset away from the end before testing +10s.
        repeat(6) { activateDescription("快退10秒") }
        compose.waitUntil(10000) { position() < 10000 }
        val paused = position()
        activateDescription("快进10秒")
        compose.waitUntil(10000) { position() >= paused + 9000 }
        activateDescription("倍速")
        activate("1.5×")
        compose.waitUntil(10000) { runtime().contains("speed=1.5") }
        back()
        back()
    }

    @Test
    fun dpadTapAndHoldSeekWithoutStealingPanelNavigation() {
        activateDescription("搜索")
        compose.onNodeWithContentDescription("搜索电影、剧集").performTextInput("肖申克")
        activateDescription("搜索作品")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("肖申克的救赎").fetchSemanticsNodes().isNotEmpty()
        }
        activate("肖申克的救赎")
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("播放").fetchSemanticsNodes().isNotEmpty()
        }
        activate("播放")
        compose.waitUntil(30000) {
            compose.onAllNodesWithTag("player-runtime").fetchSemanticsNodes().isNotEmpty() &&
                runtime().contains("frame=true")
        }
        activateDescription("暂停")
        repeat(72) { activateDescription("快退10秒") }
        compose.waitUntil(10000) { position() < 1000 }
        back() // hide controls
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.waitUntil(10000) { position() in 9900..10100 }
        org.junit.Assert.assertTrue(runtime().contains("paused=true"))
        val down = android.os.SystemClock.uptimeMillis()
        fun send(action: Int, repeat: Int, offset: Long) {
            instrumentation.sendKeySync(
                KeyEvent(down, down + offset, action, KeyEvent.KEYCODE_DPAD_RIGHT, repeat)
            )
            compose.waitForIdle()
        }
        send(KeyEvent.ACTION_DOWN, 0, 0)
        send(KeyEvent.ACTION_DOWN, 1, 500)
        send(KeyEvent.ACTION_DOWN, 2, 2000)
        send(KeyEvent.ACTION_DOWN, 3, 5000)
        compose.waitUntil(10000) { position() in 119900..120100 }
        compose.onNodeWithTag("seek-feedback").assertIsDisplayed()
        screenshot("dpad-hold-seek")
        send(KeyEvent.ACTION_UP, 0, 5100)
        compose.waitUntil(5000) {
            compose.onAllNodesWithTag("seek-feedback").fetchSemanticsNodes().isEmpty()
        }
        org.junit.Assert.assertTrue(position() in 119900..120100)
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_LEFT)
        compose.waitUntil(10000) { position() in 109900..110100 }
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_UP)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("播放进度").performSemanticsAction(
            SemanticsActions.RequestFocus
        ) {
            it()
        }
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_LEFT)
        compose.waitUntil(10000) { position() in 99900..100100 }
        activateDescription("倍速")
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_LEFT)
        compose.waitForIdle()
        org.junit.Assert.assertTrue(position() in 99900..100100)
        back()
        back()
        back()
    }

    private fun runtime() =
        compose
            .onNodeWithTag("player-runtime")
            .fetchSemanticsNode()
            .config[SemanticsProperties.StateDescription]

    private fun position() = runtime().substringAfter("position=").substringBefore(';').toLong()

    private fun screenshot(name: String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(
                InstrumentationRegistry.getInstrumentation()
                    .uiAutomation
                    .executeShellCommand("screencap -p /sdcard/Download/joyfin-" + name + ".png")
            )
            .use { it.readBytes() }
    }
}
