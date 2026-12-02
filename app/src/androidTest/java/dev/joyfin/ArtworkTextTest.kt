package dev.joyfin

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.joyfin.ui.components.*
import dev.joyfin.ui.theme.BoundlessTheme
import dev.joyfin.ui.theme.Palette
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArtworkTextTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun artworkCopyIsBrighterWithoutChangingOrdinaryDisabledOrPrimaryText() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity -> activity.setContent {
                BoundlessTheme {
                    Column(Modifier.fillMaxSize().background(Color(0xFF60809A)).padding(32.dp)) {
                        Caption("普通页面", Modifier.testTag("plain"))
                        ArtworkTextContent {
                            Caption("图片简介", Modifier.testTag("artwork"))
                            ActionButton("开始播放", {}, primary = true)
                            ActionButton("不可执行", {}, enabled = false)
                        }
                    }
                }
            } }
            fun layout(text: String): TextLayoutResult {
                val values = mutableListOf<TextLayoutResult>()
                compose.onNode(hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
                    useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(values) }
                return values.single()
            }
            val plain = layout("普通页面").layoutInput.style
            val artwork = layout("图片简介").layoutInput.style
            assertEquals(Palette.Muted, plain.color)
            assertEquals(ArtworkSecondaryText, artwork.color)
            assertEquals(FontWeight.Medium, artwork.fontWeight)
            assertTrue(artwork.shadow!!.color.alpha >= .8f)
            assertTrue(artwork.shadow!!.offset.y > 0f)
            assertTrue(artwork.shadow!!.blurRadius <= 6f)
            assertEquals(Shadow.None, layout("开始播放").layoutInput.style.shadow)
            val disabled = layout("不可执行").layoutInput.style
            assertEquals(Palette.Muted, disabled.color)
            assertEquals(Shadow.None, disabled.shadow)
            compose.onAllNodesWithText("图片简介", useUnmergedTree = true).assertCountEquals(1)
        } finally { scenario.close() }
    }

    @Test fun tightShadowChangesOnlyGlyphNeighboursAndDoesNotMoveOrDuplicateText() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var enhanced by mutableStateOf(false)
        try {
            scenario.onActivity { activity -> activity.setContent {
                BoundlessTheme {
                    Box(Modifier.fillMaxSize().background(Color(0xFF90ABC0))) {
                        ArtworkTextContent {
                            ArtworkText("H     H", Modifier.padding(48.dp).testTag("text"),
                                color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Medium,
                                shadowEnabled = enhanced)
                        }
                    }
                }
            } }
            val bounds = compose.onNodeWithTag("text").fetchSemanticsNode().boundsInRoot
            val before = compose.onRoot().captureToImage().toPixelMap()
            compose.runOnIdle { enhanced = true }
            val after = compose.onRoot().captureToImage().toPixelMap()
            assertEquals(bounds, compose.onNodeWithTag("text").fetchSemanticsNode().boundsInRoot)
            compose.onAllNodesWithText("H     H", useUnmergedTree = true).assertCountEquals(1)
            var changed = 0
            var darkened = 0
            for (y in 0 until before.height) for (x in 0 until before.width) {
                if (before[x, y] != after[x, y]) {
                    changed++
                    assertTrue("Shadow remains close to the text", x >= bounds.left - 8 && x <= bounds.right + 8 &&
                        y >= bounds.top - 8 && y <= bounds.bottom + 8)
                    if (after[x, y].red < before[x, y].red) darkened++
                }
            }
            assertTrue("Short shadow is visibly present", changed > 10 && darkened > 10)
            // The gap between two glyphs must remain the original color, not a text-area plate.
            assertEquals(before[bounds.center.x.toInt(), bounds.center.y.toInt()],
                after[bounds.center.x.toInt(), bounds.center.y.toInt()])
        } finally { scenario.close() }
    }
}
