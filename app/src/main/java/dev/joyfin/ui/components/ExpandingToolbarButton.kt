package dev.joyfin.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import dev.joyfin.ui.components.ArtworkText as Text
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.interaction.actionVisualFeedback
import dev.joyfin.ui.theme.InteractionStyle
import dev.joyfin.ui.theme.Palette
import dev.joyfin.ui.theme.rememberMotionSpec
import dev.joyfin.ui.theme.rememberMotionDuration
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** One fixed icon slot; only the name takes part in the horizontal reveal. */
@Composable
internal fun ExpandingToolbarButton(
    label: String,
    glyph: Glyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = label,
    selected: Boolean = false,
    enabled: Boolean = true,
    expandToStart: Boolean = false,
    iconSize: Dp = 22.dp,
    tint: Color = Palette.Muted,
    iconTag: String = "toolbar:icon",
    nameTag: String = "toolbar:name",
    artworkContrast: Boolean = false,
    activeTint: Color = InteractionStyle.ToolbarContent,
) {
    var focused by remember { mutableStateOf(false) }
    var touchName by remember { mutableStateOf(false) }
    val activeWindow = LocalWindowInfo.current.isWindowFocused
    val tv = LocalDeviceLayout.current.television
    val interaction = remember { MutableInteractionSource() }
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(touchName, activeWindow) {
        if (!activeWindow) touchName = false
        else if (touchName) { delay(1800); touchName = false }
    }
    val expanded = activeWindow && (focused || touchName)
    // Linear widths conserve the reserved name space while focus moves between neighbours.
    val fraction by animateFloatAsState(if (expanded) 1f else 0f,
        rememberMotionSpec(140, LinearEasing), label = "toolbarNameWidth")
    val duration = rememberMotionDuration(140)
    LaunchedEffect(expanded) {
        if (expanded) {
            delay(duration.toLong())
            withFrameNanos {}
            bringIntoView.bringIntoView()
        }
    }
    val content = if (selected || expanded) activeTint else tint
    val color by animateColorAsState(
        content.copy(alpha = content.alpha * if (enabled) 1f else InteractionStyle.DisabledAlpha),
        rememberMotionSpec(140), label = "toolbarContent",
    )
    Layout(
        modifier = modifier.height(48.dp).bringIntoViewRequester(bringIntoView).onFocusChanged { focused = it.isFocused }
            .actionVisualFeedback(focused, enabled, selected, transparent = true,
                shape = RoundedCornerShape(8.dp), interactionSource = interaction,
                selectionSurface = InteractionStyle.ToolbarSelectionSurface)
            .semantics { contentDescription = description; this.selected = selected }
            .then(Modifier.stableAction(enabled, interaction,
                onLongClick = if (!tv) ({ touchName = true }) else null,
                onClick = { touchName = false; onClick() })).clipToBounds(),
        content = {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                AppIcon(glyph, Modifier.size(iconSize).testTag(iconTag), color,
                    artworkShadow = artworkContrast)
            }
            Text(label, Modifier.padding(start = if (expandToStart) 12.dp else 0.dp,
                end = if (expandToStart) 0.dp else 12.dp).alpha(fraction)
                .then(if (expanded) Modifier.testTag(nameTag) else Modifier.clearAndSetSemantics {}),
                color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis, shadowEnabled = enabled)
        },
    ) { measurables, constraints ->
        val slot = 48.dp.roundToPx()
        val icon = measurables[0].measure(Constraints.fixed(slot, slot))
        val name = measurables[1].measure(Constraints(maxWidth = 108.dp.roundToPx(), maxHeight = slot))
        val width = constraints.constrainWidth(toolbarRevealWidth(slot, name.width, fraction))
        layout(width, slot) {
            icon.placeRelative(if (expandToStart) width - slot else 0, 0)
            name.placeRelative(if (expandToStart) width - slot - name.width else slot, (slot - name.height) / 2)
        }
    }
}

internal fun toolbarRevealWidth(slot: Int, nameWidth: Int, fraction: Float): Int =
    slot + (nameWidth * fraction.coerceIn(0f, 1f)).roundToInt()
