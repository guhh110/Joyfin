package com.guhh.joyfin

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.media3.common.*
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import androidx.test.platform.app.InstrumentationRegistry
import com.guhh.joyfin.feature.player.SubtitleLayer
import com.guhh.joyfin.playback.SubtitlePlaybackRuntime
import com.guhh.joyfin.ui.theme.JoyfinTheme
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@androidx.annotation.OptIn(UnstableApi::class)
class AssSubtitleTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun embeddedAndExternalAssRenderAndClear() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val dir = File(context.cacheDir, "ass-test").apply { mkdirs() }
        for (name in listOf("styled.mkv", "styled.ass", "plain.srt")) {
            instrumentation.context.assets.open(name).use { input ->
                File(dir, name).outputStream().use { input.copyTo(it) }
            }
        }
        lateinit var runtime: SubtitlePlaybackRuntime
        var cues by mutableStateOf<List<Cue>>(emptyList())
        var rendered = false
        compose.activityRule.scenario.onActivity { activity ->
            runtime = SubtitlePlaybackRuntime(context)
            runtime.player.addListener(
                object : Player.Listener {
                    override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                        cues = cueGroup.cues
                    }

                    override fun onRenderedFirstFrame() {
                        rendered = true
                    }
                }
            )
            activity.setContent {
                JoyfinTheme {
                    Box(Modifier.fillMaxSize()) {
                        PlayerSurface(runtime.player, Modifier.fillMaxSize())
                        SubtitleLayer(runtime, cues, Modifier.fillMaxSize())
                    }
                }
            }
            runtime.player.setMediaItem(
                MediaItem.Builder()
                    .setUri(Uri.fromFile(File(dir, "styled.mkv")))
                    .setSubtitleConfigurations(
                        listOf(
                            MediaItem.SubtitleConfiguration.Builder(
                                    Uri.fromFile(File(dir, "styled.ass"))
                                )
                                .setId("joyfin-external-128")
                                .setLabel("External ASS")
                                .setMimeType(MimeTypes.TEXT_SSA)
                                .build()
                        )
                    )
                    .build()
            )
            runtime.player.prepare()
            runtime.player.play()
        }
        try {
            compose.waitUntil(20000) {
                rendered &&
                    compose.runOnIdle {
                        runtime.player.currentTracks.groups.count {
                            it.type == C.TRACK_TYPE_TEXT
                        } >= 3
                    }
            }
            fun select(label: String) = compose.runOnIdle {
                val group =
                    runtime.player.currentTracks.groups.first { g ->
                        (0 until g.length).any { g.getTrackFormat(it).label == label }
                    }
                runtime.player.trackSelectionParameters =
                    runtime.player.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(
                            TrackSelectionOverride(group.mediaTrackGroup, listOf(0))
                        )
                        .build()
            }
            select("Embedded ASS")
            compose.waitUntil(10000) { compose.runOnIdle { runtime.ass.track != null } }
            compose.runOnIdle {
                runtime.player.seekTo(3000)
                runtime.player.pause()
            }
            compose.waitUntil(10000) { coloredPixels() > 200 }
            val first = movingCenter()
            screenshot("ass-embedded-3s")
            compose.runOnIdle { runtime.player.seekTo(13000) }
            compose.waitUntil(10000) { movingCenter() > first + 300 }
            screenshot("ass-embedded-13s")
            compose.runOnIdle { runtime.player.setPlaybackSpeed(1.5f) }
            assertEquals(1.5f, compose.runOnIdle { runtime.player.playbackParameters.speed }, .01f)
            select("External ASS")
            compose.runOnIdle { runtime.player.seekTo(3000) }
            compose.waitUntil(10000) { coloredPixels() > 200 && movingCenter() < first + 100 }
            screenshot("ass-external")
            // The overlay and all descendants must stay outside D-pad navigation.
            compose.onNodeWithTag("subtitle-layer").assertIsDisplayed()
            select("Plain SRT")
            compose.waitUntil(10000) {
                cues.any { it.text?.contains("Synthetic test subtitle") == true }
            }
            compose.waitUntil(10000) { coloredPixels() == 0 }
            screenshot("ass-to-srt")
            compose.runOnIdle {
                runtime.player.trackSelectionParameters =
                    runtime.player.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
            }
            compose.waitUntil(10000) { cues.isEmpty() && coloredPixels() == 0 }
        } finally {
            compose.runOnIdle {
                runtime.close()
                runtime.close()
            }
        }
    }

    private fun bitmap() =
        InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()

    private fun coloredPixels(): Int {
        val bitmap = bitmap()
        var count = 0
        for (y in 0 until bitmap.height step 3) for (x in 0 until bitmap.width step 3) {
            val c = bitmap.getPixel(x, y)
            if (Color.green(c) > 140 && Color.red(c) < 80 && Color.blue(c) < 80) count++
        }
        bitmap.recycle()
        return count
    }

    private fun movingCenter(): Float {
        val bitmap = bitmap()
        var sum = 0L
        var count = 0
        for (y in bitmap.height / 4 until bitmap.height / 2 step 3) for (x in
            0 until bitmap.width step 3) {
            val c = bitmap.getPixel(x, y)
            if (Color.blue(c) > 130 && Color.red(c) < 80 && Color.green(c) > 55) {
                sum += x
                count++
            }
        }
        bitmap.recycle()
        return if (count == 0) -1f else sum.toFloat() / count
    }

    private fun screenshot(name: String) {
        val bitmap = bitmap()
        File(
                InstrumentationRegistry.getInstrumentation()
                    .targetContext
                    .getExternalFilesDir(null),
                "$name.png",
            )
            .outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
