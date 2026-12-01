package dev.joyfin

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.joyfin.app.Page
import dev.joyfin.app.UiState
import dev.joyfin.browse.DetailUiState
import dev.joyfin.browse.SeriesDetailState
import dev.joyfin.browse.SeriesResource
import dev.joyfin.data.Media
import dev.joyfin.ui.AppContent
import dev.joyfin.ui.device.DeviceLayout
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.features.entry.EntryActions
import dev.joyfin.ui.model.ArtworkSource
import dev.joyfin.ui.model.BrowseActions
import dev.joyfin.ui.theme.BoundlessTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class DetailGlassLayoutTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun seriesAndMovieExtendArtworkBehindHeaderWithoutBlackStrip() = verify(1f)
    @Test fun largeFontKeepsHeaderAndIntroductionSeparated() = verify(1.5f)

    private fun verify(fontScale: Float) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var type by mutableStateOf("Series")
        var fixture: File? = null
        var backCount = 0
        try {
            scenario.onActivity { activity ->
                val file = File.createTempFile("detail-glass-", ".png", activity.cacheDir)
                fixture = file
                val bitmap = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF6699CC.toInt()) }
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
                val url = file.toURI().toString()
                val images = ArtworkSource({ url }, { url }, { null }, { null }, "", cacheNamespace = "detail-glass")
                val actions = BrowseActions(back = { backCount++ }, home = {}, open = {}, openPerson = {},
                    selectEpisode = {}, retryLibrary = {}, selectSeason = {}, library = { _, _ -> },
                    search = {}, submitSearch = {}, loadMore = {}, settings = {}, favorite = {},
                    play = { _, _, _ -> }, retry = {}, logout = {}, setAutoNext = {})
                activity.setContent {
                    BoundlessTheme {
                        val density = LocalDensity.current.density
                        CompositionLocalProvider(LocalDeviceLayout provides DeviceLayout(true, 960),
                            LocalDensity provides Density(density, fontScale)) {
                            val input = LocalInputModeManager.current
                            LaunchedEffect(Unit) { input.requestInputMode(InputMode.Keyboard) }
                            val media = Media(type, "群山之间：漫长旅途与归来的故事（演示）", type,
                                backdropTag = "fixture", overview = "原色毛玻璃背景与顶部导航叠放验收。")
                            AppContent(UiState(page = Page.DETAIL, detail = DetailUiState(item = media,
                                entryType = type, ready = true, visit = if (type == "Series") 1 else 2,
                                series = if (type == "Series") SeriesDetailState(seriesId = "Series",
                                    recommendation = SeriesResource.Ready(Media("episode", "第一集", "Episode", season = 1, episode = 1))) else null)),
                                actions, images, false, EntryActions({}, { _, _ -> }, {}, {}, {}))
                        }
                    }
                }
            }
            for (current in listOf("Series", "Movie")) {
                compose.runOnIdle { type = current }
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithTag("detail:backdrop:ready").fetchSemanticsNodes().isNotEmpty()
                }
                compose.waitForIdle()
                val root = compose.onRoot().getUnclippedBoundsInRoot()
                val hero = compose.onNodeWithTag("detail:hero").getUnclippedBoundsInRoot()
                val header = compose.onNodeWithTag("cinema:header").getUnclippedBoundsInRoot()
                assertEquals("Artwork starts at the top, not below chrome", root.top, hero.top)
                assertEquals("Hero is the entire viewport", root.bottom, hero.bottom)
                assertTrue(header.top >= hero.top && header.bottom < hero.bottom)
                val screen = compose.onRoot().captureToImage().toPixelMap()
                for (y in listOf(.015f, .15f, .42f, .96f)) {
                    val pixel = screen[(screen.width * .975f).toInt(), (screen.height * y).toInt()]
                    assertEquals("No black header/footer or color wash ($current, y=$y)", 102 / 255f, pixel.red, .02f)
                    assertEquals(153 / 255f, pixel.green, .02f)
                    assertEquals(204 / 255f, pixel.blue, .02f)
                }
                val play = compose.onNodeWithTag("detail:play").getUnclippedBoundsInRoot()
                assertTrue("Introduction stays below navigation", play.top > header.bottom)
                compose.onNodeWithTag("header:back").performSemanticsAction(SemanticsActions.RequestFocus)
                    .assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
                try { compose.waitUntil(5_000) {
                    compose.onAllNodes(hasTestTag("detail:play") and isFocused()).fetchSemanticsNodes().isNotEmpty()
                } } catch (timeout: ComposeTimeoutException) {
                    throw AssertionError("Down on $current: ${compose.onAllNodes(isFocused()).printToString()}", timeout)
                }
                compose.onNodeWithTag("detail:play").assertIsFocused()
                    .performKeyInput { pressKey(Key.DirectionUp) }
                compose.waitUntil(5_000) {
                    compose.onAllNodes(hasTestTag("header:back") and isFocused()).fetchSemanticsNodes().isNotEmpty()
                }
                compose.onNodeWithTag("header:back").performClick()
            }
            compose.runOnIdle { assertEquals(2, backCount) }
        } finally { scenario.close(); fixture?.delete() }
    }
}
