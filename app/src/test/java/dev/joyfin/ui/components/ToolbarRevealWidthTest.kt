package dev.joyfin.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolbarRevealWidthTest {
    @Test fun revealKeepsFixedIconSlot() {
        assertEquals(48, toolbarRevealWidth(48, 108, 0f))
        assertEquals(156, toolbarRevealWidth(48, 108, 1f))
    }

    @Test fun revealAndReverseStayContinuousAndBounded() {
        assertEquals(48, toolbarRevealWidth(48, 108, -1f))
        assertEquals(156, toolbarRevealWidth(48, 108, 2f))
        assertEquals(102, toolbarRevealWidth(48, 108, .5f))
        assertEquals(75, toolbarRevealWidth(48, 108, .25f))
    }

    @Test fun adjacentLinearRevealsConserveSpace() {
        listOf(0f, .1f, .25f, .5f, .75f, 1f).forEach { fraction ->
            assertEquals(204, toolbarRevealWidth(48, 108, fraction) + toolbarRevealWidth(48, 108, 1f - fraction))
        }
    }
}
