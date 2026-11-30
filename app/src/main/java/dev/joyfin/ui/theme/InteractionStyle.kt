package dev.joyfin.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** A quiet fill identifies a stored value; ordinary controls use a silver focus outline. */
object InteractionStyle {
    val Content = Color(0xFFE5E5E8)
    val Secondary = Color(0xFF9698A0)
    val Focus = Color(0xFFCDD0D5)
    val Selection = Color(0xFFB9BDC4)
    val PrimarySurface = Color.White
    val PrimaryContent = Color(0xFF0B0B0D)
    const val PrimaryFocusScale = 1.06f
    val SelectionSurface = Color.White.copy(alpha = .08f)
    val ToolbarSelectionSurface = Color.White.copy(alpha = .20f)
    val ToolbarContent = Color(0xFFF4F4F6)
    val PressOverlay = Color.White.copy(alpha = .06f)
    val FocusWidth = 1.5.dp
    const val DisabledAlpha = .45f
}

internal data class InteractionAppearance(
    val surface: Color,
    val outline: Color,
    val press: Color,
    val scale: Float,
)

/** Pure state mapping shared by every control and tested without a device. */
internal fun interactionAppearance(
    focused: Boolean,
    selected: Boolean,
    pressed: Boolean,
    enabled: Boolean,
    primary: Boolean,
    restingSurface: Color,
    selectionSurface: Color = InteractionStyle.SelectionSurface,
): InteractionAppearance = InteractionAppearance(
    surface = when {
        primary -> InteractionStyle.PrimarySurface.copy(alpha = if (enabled) 1f else InteractionStyle.DisabledAlpha)
        selected -> selectionSurface.copy(alpha = selectionSurface.alpha * if (enabled) 1f else InteractionStyle.DisabledAlpha)
        else -> restingSurface
    },
    // Disabled TV controls retain a visible remote focus slot, but never react to presses.
    outline = if (focused && !primary) InteractionStyle.Focus else Color.Transparent,
    press = if (pressed && enabled) {
        if (primary) Color.Black.copy(alpha = .08f) else InteractionStyle.PressOverlay
    } else Color.Transparent,
    scale = if (primary && focused) InteractionStyle.PrimaryFocusScale else 1f,
)

/** Primary identity stays white with dark content, independent of focus and selection. */
@Composable
internal fun primaryActionContentColor(enabled: Boolean = true): Color {
    val color by animateColorAsState(InteractionStyle.PrimaryContent.copy(alpha = if (enabled) 1f else InteractionStyle.DisabledAlpha),
        rememberMotionSpec(MotionTokens.FocusDurationMs), label = "primaryActionContent")
    return color
}
