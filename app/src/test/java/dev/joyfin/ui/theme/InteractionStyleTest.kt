package dev.joyfin.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class InteractionStyleTest {
    private fun appearance(focused: Boolean = false, selected: Boolean = false,
        pressed: Boolean = false, enabled: Boolean = true, primary: Boolean = false) =
        interactionAppearance(focused, selected, pressed, enabled, primary, Color.Transparent)

    @Test fun focusDoesNotSelectOrChangeSurface() {
        val idle = appearance()
        val focus = appearance(focused = true)
        assertEquals(idle.surface, focus.surface)
        assertEquals(InteractionStyle.Focus, focus.outline)
    }

    @Test fun selectionHasNoFocusOutline() {
        val selected = appearance(selected = true)
        assertEquals(InteractionStyle.SelectionSurface, selected.surface)
        assertEquals(.08f, selected.surface.alpha, .005f)
        assertEquals(Color.Transparent, selected.outline)
    }

    @Test fun focusAndSelectionRemainIndependent() {
        val both = appearance(focused = true, selected = true)
        assertEquals(appearance(selected = true).surface, both.surface)
        assertEquals(InteractionStyle.Focus, both.outline)
    }

    @Test fun toolbarSelectionOverrideDoesNotChangeOrdinarySelection() {
        val toolbar = interactionAppearance(true, true, false, true, false, Color.Transparent,
            InteractionStyle.ToolbarSelectionSurface)
        assertEquals(.20f, toolbar.surface.alpha, .005f)
        assertEquals(InteractionStyle.Focus, toolbar.outline)
        assertEquals(.08f, appearance(selected = true).surface.alpha, .005f)
    }

    @Test fun disabledToolbarSelectionRemainsDimmedAndFocusable() {
        val toolbar = interactionAppearance(true, true, true, false, false, Color.Transparent,
            InteractionStyle.ToolbarSelectionSurface)
        assertEquals(.09f, toolbar.surface.alpha, .005f)
        assertEquals(InteractionStyle.Focus, toolbar.outline)
        assertEquals(Color.Transparent, toolbar.press)
    }

    @Test fun selectionOverrideDoesNotFillUnselectedOrReplacePrimarySurface() {
        val idle = interactionAppearance(true, false, false, true, false, Color.Transparent,
            InteractionStyle.ToolbarSelectionSurface)
        assertEquals(Color.Transparent, idle.surface)
        val primary = interactionAppearance(true, true, false, true, true, Color.Transparent,
            InteractionStyle.ToolbarSelectionSurface)
        assertEquals(InteractionStyle.PrimarySurface, primary.surface)
        assertEquals(Color.Transparent, primary.outline)
    }

    @Test fun pressDoesNotEraseSelection() {
        val selected = appearance(selected = true, pressed = true)
        assertEquals(InteractionStyle.SelectionSurface, selected.surface)
        assertTrue(selected.press.alpha > 0f)
    }

    @Test fun disabledTvControlCanFocusButCannotReactToPress() {
        val disabled = appearance(enabled = false, focused = true, pressed = true, selected = true)
        assertEquals(InteractionStyle.Focus, disabled.outline)
        assertEquals(Color.Transparent, disabled.press)
        assertEquals(.036f, disabled.surface.alpha, .005f)
    }

    @Test fun primaryActionIsNotSelection() {
        val primary = appearance(primary = true, focused = true)
        assertEquals(InteractionStyle.PrimarySurface, primary.surface)
        assertEquals(Color.Transparent, primary.outline)
        assertEquals(primary, appearance(primary = true, focused = true, selected = true))
    }

    @Test fun primaryFocusScalesWhiteSurfaceWithoutAnOutline() {
        val idle = appearance(primary = true)
        val focused = appearance(primary = true, focused = true)
        assertEquals(Color.White, idle.surface)
        assertEquals(Color.White, focused.surface)
        assertEquals(1f, idle.scale, 0f)
        assertEquals(1.06f, focused.scale, 0f)
        assertEquals(1f, appearance(focused = true).scale, 0f)
        assertEquals(Color.Transparent, idle.outline)
        assertEquals(Color.Transparent, focused.outline)
    }

    @Test fun disabledPrimaryKeepsItsSurfaceAndCanScaleWithoutPressFeedback() {
        val idle = appearance(primary = true, enabled = false)
        val focused = appearance(primary = true, enabled = false, focused = true, pressed = true)
        assertEquals(InteractionStyle.PrimarySurface.copy(alpha = .45f), idle.surface)
        assertEquals(idle.surface, focused.surface)
        assertEquals(1.06f, focused.scale, 0f)
        assertEquals(Color.Transparent, focused.outline)
        assertEquals(Color.Transparent, focused.press)
    }

    @Test fun primaryPressUsesContrastingOverlayWithoutReplacingFocusOrSelection() {
        val primary = appearance(primary = true, focused = true, selected = true, pressed = true)
        assertEquals(InteractionStyle.PrimarySurface, primary.surface)
        assertEquals(Color.Black.copy(alpha = .08f), primary.press)
        assertEquals(Color.Black.copy(alpha = .08f), appearance(primary = true, pressed = true).press)
        assertEquals(Color.Transparent, primary.outline)
    }

    @Test fun stateTokensAreNeutralAndFocusIsThin() {
        listOf(InteractionStyle.Content, InteractionStyle.Secondary, InteractionStyle.Focus,
            InteractionStyle.Selection).forEach {
            assertTrue(kotlin.math.abs(it.red - it.green) < .04f)
            assertTrue(kotlin.math.abs(it.green - it.blue) < .04f)
        }
        assertEquals(1.5f, InteractionStyle.FocusWidth.value, 0f)
    }
}
