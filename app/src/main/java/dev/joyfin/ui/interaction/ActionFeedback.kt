package dev.joyfin.ui.interaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.zIndex
import dev.joyfin.ui.theme.InteractionStyle
import dev.joyfin.ui.theme.MotionTokens
import dev.joyfin.ui.theme.Palette
import dev.joyfin.ui.theme.interactionAppearance
import dev.joyfin.ui.theme.rememberMotionSpec

/** Primary focus scales only the drawing layer; ordinary controls retain their inset ring. */
@Composable
fun Modifier.actionVisualFeedback(
    focused: Boolean,
    enabled: Boolean = true,
    selected: Boolean = false,
    primary: Boolean = false,
    transparent: Boolean = false,
    borderOnly: Boolean = false,
    shape: Shape,
    interactionSource: MutableInteractionSource? = null,
    focusOutline: Boolean = true,
    selectionSurface: Color = InteractionStyle.SelectionSurface,
): Modifier {
    val pressed = interactionSource?.collectIsPressedAsState()?.value == true
    val activeFocus = focused && LocalWindowInfo.current.isWindowFocused
    val appearance = interactionAppearance(activeFocus && focusOutline, selected, pressed, enabled, primary,
        if (transparent || borderOnly) Color.Transparent else Palette.Surface, selectionSurface)
    val spec = rememberMotionSpec<Color>(MotionTokens.FocusDurationMs)
    val surface = animateColorAsState(appearance.surface, spec, label = "actionSurface")
    val outline = animateColorAsState(appearance.outline, spec, label = "actionOutline")
    val press = animateColorAsState(appearance.press,
        rememberMotionSpec(MotionTokens.PressDurationMs), label = "actionPress")
    val scale = animateFloatAsState(appearance.scale,
        rememberMotionSpec(MotionTokens.FocusDurationMs), label = "primaryFocusScale")
    return this.zIndex(if (activeFocus || scale.value > 1f) 1f else 0f)
        .then(if (primary) Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value } else Modifier)
        .clip(shape).drawWithCache {
        val background = shape.createOutline(size, layoutDirection, this)
        // An inset fixed-width ring remains visible without clipping or resizing the content.
        val inset = InteractionStyle.FocusWidth.toPx() / 2
        val ring = shape.createOutline(Size((size.width - inset * 2).coerceAtLeast(0f),
            (size.height - inset * 2).coerceAtLeast(0f)), layoutDirection, this)
        onDrawWithContent {
            if (!borderOnly) drawOutline(background, surface.value)
            drawOutline(background, press.value)
            drawContent()
            if (outline.value.alpha > 0f) {
                translate(inset, inset) {
                    drawOutline(ring, outline.value, style = Stroke(InteractionStyle.FocusWidth.toPx()))
                }
            }
        }
    }
}
