package com.guhh.joyfin

import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** Black-box test: never loads or replaces the optimized target app's classes. */
class ReleaseAcceptanceTest {
    @Before
    fun requireReleaseAcceptanceOptIn() {
        assumeTrue(
            "Explicit releaseAcceptance=true is required",
            InstrumentationRegistry.getArguments().getString("releaseAcceptance") == "true",
        )
    }

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val ui
        get() = instrumentation.uiAutomation

    private val target = "com.guhh.joyfin.releasecheck"

    private fun shell(command: String): String =
        android.os.ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(command)).use {
            String(it.readBytes())
        }

    private fun nodes(): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        fun visit(node: AccessibilityNodeInfo?) {
            if (node == null) return
            result.add(node)
            for (i in 0 until node.childCount) visit(node.getChild(i))
        }
        visit(ui.rootInActiveWindow)
        return result
    }

    private fun await(message: String, timeout: Long = 20000, condition: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < end) {
            if (condition()) return
            SystemClock.sleep(150)
        }
        throw AssertionError(message)
    }

    private fun find(label: String) =
        nodes().firstOrNull {
            it.text?.toString() == label || it.contentDescription?.toString() == label
        }

    private fun click(label: String) {
        await("Missing control: $label") { find(label) != null }
        var node = find(label)!!
        while (!node.isClickable && node.parent != null) node = node.parent
        assertTrue("Cannot activate $label", node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
    }

    private fun setField(index: Int, value: String) {
        val field = nodes().filter { it.className?.toString() == "android.widget.EditText" }[index]
        assertTrue(field.performAction(AccessibilityNodeInfo.ACTION_FOCUS))
        assertTrue(
            field.performAction(
                AccessibilityNodeInfo.ACTION_SET_TEXT,
                Bundle().apply {
                    putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        value,
                    )
                },
            )
        )
    }

    private fun key(code: Int) {
        shell("input keyevent $code")
        ui.waitForIdle(150, 2000)
    }

    private fun screenshot(name: String) {
        val bitmap = ui.takeScreenshot()
        File(instrumentation.targetContext.getExternalFilesDir(null), "release-$name.png")
            .outputStream()
            .use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun runtime() =
        nodes()
            .mapNotNull { it.stateDescription?.toString() }
            .firstOrNull { it.startsWith("frame=") }
            .orEmpty()

    private fun position() =
        runtime().substringAfter("position=", "-1").substringBefore(';').toLong()

    private fun search(query: String, title: String) {
        shell("am force-stop $target")
        shell("am start -W -n $target/com.guhh.joyfin.MainActivity")
        click("搜索")
        await("Search input unavailable") {
            nodes().any { it.className?.toString() == "android.widget.EditText" }
        }
        setField(0, query)
        click("搜索作品")
        await("Search result missing") {
            nodes().any {
                it.text?.toString() == title &&
                    it.className?.toString() == "android.widget.TextView"
            }
        }
        var result =
            nodes().first {
                it.text?.toString() == title &&
                    it.className?.toString() == "android.widget.TextView"
            }
        while (!result.isClickable && result.parent != null) result = result.parent
        assertTrue(result.performAction(AccessibilityNodeInfo.ACTION_CLICK))
    }

    @Test
    fun optimizedAssAudioAndCrossSeasonPlayback() {
        search("肖申克", "肖申克的救赎")
        click("播放")
        await("ASS sample first frame missing", 30000) { runtime().contains("frame=true") }
        click("暂停")
        repeat(72) { click("快退10秒") }
        await("ASS sample reset failed") { position() < 1000 }
        click("字幕")
        click("Chinese - ASS - 外部")
        await("ASS track not selected") { runtime().contains("subtitle=2") }
        click("暂停")
        await("ASS sample not advancing") { position() in 2000..7000 }
        click("暂停")
        click("隐藏控制栏")
        await("No ASS subtitle pixels were drawn") {
            val bitmap = ui.takeScreenshot()
            var bright = 0
            for (y in (bitmap.height * .88).toInt() until bitmap.height step 2) for (x in
                bitmap.width / 3 until bitmap.width * 2 / 3 step 2) {
                val c = bitmap.getPixel(x, y)
                if (
                    android.graphics.Color.red(c) > 170 &&
                        android.graphics.Color.green(c) > 170 &&
                        android.graphics.Color.blue(c) > 170
                )
                    bright++
            }
            bitmap.recycle()
            bright > 80
        }
        screenshot("ass-visible")
        key(KeyEvent.KEYCODE_DPAD_UP)
        click("字幕")
        click("关闭字幕")
        await("ASS disable failed") { runtime().contains("subtitle=-1") }
        search("双音轨测试", "双音轨测试 (2025)")
        click("播放")
        await("Dual audio first frame missing", 30000) { runtime().contains("frame=true") }
        click("暂停")
        click("音轨")
        await("Audio menu unavailable") {
            nodes().count { it.text?.toString() == "und" } == 2 &&
                nodes().any { it.isClickable && it.isFocused }
        }
        key(KeyEvent.KEYCODE_DPAD_DOWN)
        key(KeyEvent.KEYCODE_DPAD_CENTER)
        await("Second audio track not selected") { runtime().contains("audio=1") }
        search("人生切割术", "人生切割术")
        await("Series resume control missing") {
            nodes().any { it.text?.toString()?.startsWith("继续播放") == true }
        }
        click(nodes().first { it.text?.toString()?.startsWith("继续播放") == true }.text.toString())
        await("Series first frame missing", 30000) { runtime().contains("frame=true") }
        click("选集")
        click("第 1 季")
        await("Episode list unavailable") {
            if (nodes().any { it.text?.toString()?.startsWith("第 12 集 ·") == true }) true
            else {
                nodes()
                    .firstOrNull { it.isScrollable }
                    ?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                false
            }
        }
        val episode =
            nodes().first { it.text?.toString()?.startsWith("第 12 集 ·") == true }.text.toString()
        click(episode)
        await("Season one episode did not start", 30000) {
            find("人生切割术 · 第 1 季") != null && runtime().contains("frame=true")
        }
        click("下一集")
        await("Cross-season next did not start", 30000) {
            find("人生切割术 · 第 2 季") != null && runtime().contains("frame=true")
        }
        screenshot("cross-season")
        println("RELEASE_ACCEPTANCE ass-pixels-audio-track-cross-season PASS")
    }

    @Test
    fun signedOptimizedAppCanBrowsePlayAndSeek() {
        val flags = ui.serviceInfo
        flags.flags = flags.flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        ui.serviceInfo = flags
        shell("am force-stop $target")
        shell("am start -W -n $target/com.guhh.joyfin.MainActivity")
        await("Login or home was not displayed") { find("连接服务器") != null || find("首页") != null }
        if (find("连接服务器") != null) {
            val args = InstrumentationRegistry.getArguments()
            setField(1, args.getString("jellyfinUser") ?: "guhh")
            setField(2, requireNotNull(args.getString("jellyfinPassword")))
            click("连接服务器")
        }
        await("Signed release failed to log in", 30000) { find("继续观看") != null }
        screenshot("home")
        click("电影")
        await("Library unavailable") { find("全部") != null }
        click("未看")
        await("Filter did not stay selected") {
            var node = find("未看")
            while (node != null && !node.isClickable) node = node.parent
            node?.isSelected == true || node?.stateDescription?.toString()?.contains("已选择") == true
        }
        click("搜索")
        await("Search field unavailable") {
            nodes().any { it.className?.toString() == "android.widget.EditText" }
        }
        setField(0, "肖申克")
        click("搜索作品")
        click("肖申克的救赎")
        click("播放")
        await("Release video first frame missing: " + runtime(), 45000) {
            runtime().contains("frame=true")
        }
        val before = position()
        await("Playback time did not advance") { position() > before + 1500 }
        click("暂停")
        await("Pause did not apply") { runtime().contains("paused=true") }
        repeat(72) { click("快退10秒") }
        await("Cannot seek to start") { position() < 1000 }
        click("快进10秒")
        await("Seek did not apply") { position() in 9900..10100 }
        click("倍速")
        click("1.5×")
        await("Speed did not apply") { runtime().contains("speed=1.5") }
        click("字幕")
        screenshot("subtitle-menu")
        // Only actual text labels from the current target are reported; no private URLs are read.
        println(
            "RELEASE_SUBTITLE_LABELS=" +
                nodes().mapNotNull { it.text?.toString() }.filter { it.isNotBlank() }
        )
        key(KeyEvent.KEYCODE_BACK)
        click("隐藏控制栏")
        key(KeyEvent.KEYCODE_DPAD_RIGHT)
        await("D-pad tap failed") { position() in 19900..20100 }
        shell("input keyevent --longpress KEYCODE_DPAD_RIGHT")
        await("D-pad long press failed") { position() >= 39000 }
        screenshot("seek")
        key(KeyEvent.KEYCODE_DPAD_UP)
        key(KeyEvent.KEYCODE_BACK)
        key(KeyEvent.KEYCODE_BACK)
        click("播放")
        await("Resume failed", 30000) { runtime().contains("frame=true") && position() >= 30000 }
        screenshot("player")
        println(
            "RELEASE_ACCEPTANCE core-login-library-search-first-frame-pause-seek-speed-dpad-resume PASS"
        )
    }
}
