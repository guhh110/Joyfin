package com.guhh.joyfin

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.guhh.joyfin.app.CinemaHeader
import com.guhh.joyfin.app.navigation.Destination
import com.guhh.joyfin.data.demo.DemoMediaRepository
import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.data.repository.HomeFeed
import com.guhh.joyfin.feature.detail.DetailScreen
import com.guhh.joyfin.feature.detail.DetailUiState
import com.guhh.joyfin.feature.home.HomeScreen
import com.guhh.joyfin.feature.settings.SettingsPanel
import com.guhh.joyfin.ui.theme.JoyfinTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

/** Fixed user-provided prototype fixtures, separate from network/real playback tests. */
class PrototypeVisualTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun capturePrototypeScreens() {
        val media = runBlocking { DemoMediaRepository().getMediaStream().first() }
        var screen by mutableStateOf("home")
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                JoyfinTheme {
                    val requesters = remember { List(4) { FocusRequester() } }
                    Box(Modifier.fillMaxSize()) {
                        when (screen) {
                            "home" ->
                                HomeScreen(
                                    media,
                                    HomeFeed(
                                        media.take(4),
                                        media.take(4),
                                        media.sortedByDescending { it.addedOrder },
                                        media.sortedBy { it.recommendationOrder },
                                    ),
                                    {},
                                    {},
                                    0,
                                    true,
                                )
                            else ->
                                DetailScreen(
                                    DetailUiState.Ready(media[0], media[0].seasons[0]),
                                    {},
                                    {},
                                    {},
                                    true,
                                )
                        }
                        CinemaHeader(
                            if (screen == "home") Destination.Home
                            else Destination.Detail(media[0].id),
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
                        )
                    }
                    if (screen == "settings")
                        SettingsPanel(true, {}, true, {}, true, {}, "家庭媒体库", {}, {})
                }
            }
        }
        compose.waitForIdle()
        shot("home")
        val playBounds = compose.onNodeWithText("播放").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(
            "Play action should match prototype y=519px",
            playBounds.top in 505f..530f,
        )
        val firstCard =
            compose
                .onAllNodesWithText("人生切割术")
                .fetchSemanticsNodes()
                .first { it.boundsInRoot.top > 600f }
                .boundsInRoot
        org.junit.Assert.assertEquals(116f, firstCard.left, 2f)
        // User-approved taller hero adds 72px; the remaining card geometry stays unchanged.
        org.junit.Assert.assertEquals(781f, firstCard.top, 3f)
        org.junit.Assert.assertTrue(
            "Continue-watching card must fit in the first viewport",
            firstCard.bottom <= 1080f,
        )
        for (label in listOf("今晚精选", "人生切割术", "SEVERANCE", "工作与生活之间，藏着另一个你。", "播放")) {
            println(
                "PROTOTYPE_BOUNDS " +
                    label +
                    " " +
                    compose.onAllNodesWithText(label).fetchSemanticsNodes().map { it.boundsInRoot }
            )
        }
        compose.runOnIdle { screen = "detail" }
        compose.waitForIdle()
        shot("detail")
        compose.runOnIdle { screen = "settings" }
        compose.waitForIdle()
        shot("settings")
    }

    private fun shot(name: String) {
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        android.os.ParcelFileDescriptor.AutoCloseInputStream(
                InstrumentationRegistry.getInstrumentation()
                    .uiAutomation
                    .executeShellCommand(
                        "screencap -p /sdcard/Download/prototype-native-" + name + ".png"
                    )
            )
            .use { it.readBytes() }
    }
}
