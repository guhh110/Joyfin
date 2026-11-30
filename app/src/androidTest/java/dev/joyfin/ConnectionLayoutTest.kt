package dev.joyfin

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.joyfin.session.EntryState
import dev.joyfin.ui.device.DeviceLayout
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.features.entry.ConnectionRoute
import dev.joyfin.ui.features.entry.EntryActions
import dev.joyfin.ui.interaction.RememberScreenFocus
import dev.joyfin.ui.theme.BoundlessTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ConnectionLayoutTest {
    @get:Rule val compose = createEmptyComposeRule()
    @get:Rule val testName = TestName()

    private fun withConnection(
        tv: Boolean = false,
        initial: EntryState = EntryState(),
        login: Boolean = false,
        fontScale: Float = 1f,
        connectError: String? = null,
        onConnect: (String) -> Unit = {},
        onCancel: () -> Unit = {},
        onDiscover: () -> Unit = {},
        onStopDiscovery: () -> Unit = {},
        verify: () -> Unit,
    ) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                // The TV emulator forces landscape on recreation. Constrain the phone surface
                // instead of requesting portrait and losing the injected test content.
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                activity.setContent {
                    var state by remember { mutableStateOf(initial) }
                    BoundlessTheme {
                        val density = LocalDensity.current
                        CompositionLocalProvider(
                            LocalDeviceLayout provides DeviceLayout(tv, if (tv) 960 else 360),
                            LocalDensity provides Density(density.density, fontScale),
                        ) {
                            val input = LocalInputModeManager.current
                            LaunchedEffect(tv) {
                                input.requestInputMode(if (tv) InputMode.Keyboard else InputMode.Touch)
                            }
                            RememberScreenFocus("auth:input") {
                                Box(if (tv) Modifier else Modifier.width(360.dp).fillMaxHeight()) {
                                    ConnectionRoute(state, EntryActions(
                                        connect = {
                                            onConnect(it)
                                            state = state.copy(error = connectError)
                                        },
                                        login = { _, _ -> }, changeServer = {}, retry = {},
                                        cancel = onCancel, discoverServers = onDiscover,
                                        cancelDiscovery = onStopDiscovery,
                                    ), login = login)
                                }
                            }
                        }
                    }
                }
            }
            verify()
            compose.waitForIdle()
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val directory = File(instrumentation.targetContext.filesDir, "connection-layout").apply { mkdirs() }
            File(directory, "${testName.methodName}.png").outputStream().use {
                compose.onNodeWithTag("entry:screen").captureToImage().asAndroidBitmap()
                    .compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally { scenario.close() }
    }

    private fun assertMinimalConnection() {
        compose.onNodeWithText("连接媒体库").assertIsDisplayed()
        compose.onNodeWithContentDescription("服务器地址").assertIsDisplayed()
        compose.onNodeWithText("连接服务器").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("查找局域网服务器").assertIsDisplayed().assertHasClickAction()
        listOf(
            "输入 Jellyfin 服务器地址，或查找同一局域网中的服务器。",
            "支持局域网 IP（如 192.168.1.8:8096）或公网域名反向代理",
            "端到端直连你的私有 Jellyfin 服务器，凭据仅安全保存在本地",
            "BOUNDLESS CINEMA", "01 / 02", "请填写服务器地址",
        ).forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test fun mobileConnectionHasOnlyEssentialCopy() = withConnection { assertMinimalConnection() }

    @Test fun tvConnectionHasOnlyEssentialCopy() = withConnection(tv = true) { assertMinimalConnection() }

    @Test fun mobileAddressCanBeEnteredAndSubmitted() {
        var connected = ""
        withConnection(onConnect = { connected = it }) {
            compose.onNodeWithTag("auth:input").performTextInput("http://192.168.1.8:8096")
            compose.onNodeWithTag("auth:submit").performScrollTo().performClick()
            compose.runOnIdle { assertEquals("http://192.168.1.8:8096", connected) }
        }
    }

    @Test fun validationErrorAppearsOnlyAfterSubmitting() = withConnection(connectError = "请填写服务器地址") {
        compose.onNodeWithText("请填写服务器地址").assertDoesNotExist()
        compose.onNodeWithTag("auth:submit").performClick()
        compose.onAllNodesWithText("请填写服务器地址").assertCountEquals(1)
        compose.onNodeWithText("请填写服务器地址").assertIsDisplayed()
    }

    @Test fun tvRemoteNavigatesDirectlyBetweenActions() = withConnection(tv = true) {
        compose.onNodeWithTag("auth:input").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithTag("auth:input").performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithTag("auth:submit").assertIsFocused()
        compose.onNodeWithTag("auth:submit").performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithTag("auth:discover").assertIsFocused()
    }

    private fun assertBusyCanCancel(tv: Boolean) {
        var cancelled = 0
        withConnection(tv = tv, initial = EntryState(busy = true), onCancel = { cancelled++ }) {
            compose.onNodeWithTag("auth:input").assertIsNotEnabled()
            compose.onNodeWithTag("auth:discover").assertIsNotEnabled()
            compose.onNodeWithContentDescription("取消连接").assertIsEnabled().performClick()
            compose.runOnIdle { assertEquals(1, cancelled) }
        }
    }

    @Test fun mobileBusyStateCanStillCancel() = assertBusyCanCancel(tv = false)

    @Test fun tvBusyStateCanStillCancel() = assertBusyCanCancel(tv = true)

    @Test fun tvDiscoveryReturnsToItsEntry() {
        var scans = 0
        var stops = 0
        withConnection(tv = true, onDiscover = { scans++ }, onStopDiscovery = { stops++ }) {
            compose.onNodeWithTag("auth:discover").performClick()
            compose.onNodeWithText("局域网服务器").assertIsDisplayed()
            compose.runOnIdle { assertEquals(1, scans) }
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
            compose.waitUntil(5000) {
                compose.onAllNodes(hasTestTag("auth:discover") and isFocused()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.runOnIdle { assertEquals(1, stops) }
        }
    }

    @Test fun mobileLargeTextKeepsActionsReachable() = withConnection(fontScale = 2f) {
        compose.onNodeWithTag("auth:submit").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("auth:discover").performScrollTo().assertIsDisplayed()
    }

    @Test fun accountLoginKeepsItsExistingFooter() = withConnection(tv = true, login = true) {
        compose.onNodeWithText("账号登录").assertIsDisplayed()
        compose.onNodeWithText("BOUNDLESS CINEMA").assertIsDisplayed()
        compose.onNodeWithText("02 / 02").assertIsDisplayed()
    }
}
