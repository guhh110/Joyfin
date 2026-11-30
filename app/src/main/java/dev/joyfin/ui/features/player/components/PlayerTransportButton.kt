package dev.joyfin.ui.features.player.components

import dev.joyfin.ui.theme.Palette
import dev.joyfin.ui.theme.primaryActionContentColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.joyfin.ui.components.stableAction
import dev.joyfin.ui.theme.MotionTokens
import dev.joyfin.ui.theme.rememberMotionSpec
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.interaction.actionVisualFeedback

/** TV primary focus scales the drawing layer without moving neighboring transport controls. */
@Composable
internal fun PlayerTransportButton(
    label: String,
    size: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val pressed by interactionSource.collectIsPressedAsState()

    val colorSpec = rememberMotionSpec<Color>(MotionTokens.FocusDurationMs)
    val pressColorSpec = rememberMotionSpec<Color>(MotionTokens.PressDurationMs)

    val television = LocalDeviceLayout.current.television
    val baseTint = if (television && primary) primaryActionContentColor() else Palette.Text
    val targetTint = if (pressed && enabled) baseTint.copy(alpha = 0.82f) else baseTint

    val nonPrimaryTint by
        animateColorAsState(targetValue = targetTint, animationSpec = if (pressed) pressColorSpec else colorSpec, label = "tint")
    val animatedTint = if (television && primary) baseTint else nonPrimaryTint

    Box(
        modifier
            .size(size)
            .onFocusChanged { focused = it.isFocused }
            .actionVisualFeedback(focused = focused, enabled = enabled,
                primary = television && primary, transparent = true, shape = CircleShape,
                interactionSource = interactionSource)
            .semantics { contentDescription = label }
            .stableAction(enabled, interactionSource, onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalTransportTint provides animatedTint.copy(alpha = if (enabled) 1f else if (television && primary) .45f else .6f)
        ) {
            content()
        }
    }
}

internal val LocalTransportTint = staticCompositionLocalOf { Color(0xFFF4F4F6) }
