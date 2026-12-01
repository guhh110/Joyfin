package dev.joyfin.ui.features.player.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import dev.joyfin.playback.SeekPreviewActions
import dev.joyfin.playback.SeekPreviewState
import dev.joyfin.playback.SkipRange
import dev.joyfin.ui.components.Caption
import dev.joyfin.ui.components.timeLabel
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.interaction.focusTarget
import dev.joyfin.ui.theme.Palette
import dev.joyfin.ui.theme.InteractionStyle

@Composable
fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    preview: SeekPreviewState?,
    actions: SeekPreviewActions,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    skipRanges: List<SkipRange> = emptyList(),
) {
    val canvasText = Palette.Text
    val canvasMuted = Palette.Muted
    val tv = LocalDeviceLayout.current.television
    var width by remember { mutableIntStateOf(1) }
    var focused by remember { mutableStateOf(false) }
    val activeFocus = focused && LocalWindowInfo.current.isWindowFocused
    val currentActions by rememberUpdatedState(actions)
    val knownDuration = durationMs > 0
    val draft =
        if (knownDuration) preview?.targetMs?.toFloat()?.div(durationMs)?.coerceIn(0f, 1f) else null
    val fraction = if (knownDuration) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val rangeDescription = if (knownDuration) skipTimelineDescription(skipRanges) else ""
    Column(modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            // Narrow/large-font surfaces reserve a second line before seeking, avoiding reflow.
            val rowHeight = (if (maxWidth / fontScale < 280.dp) 60.dp else 36.dp) * fontScale
            Row(Modifier.fillMaxWidth().heightIn(min = rowHeight),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    if (preview != null) SeekTooltip(preview)
                    else Caption(timeLabel(positionMs), Modifier.testTag("player:position"), color = canvasText)
                }
                Caption(if (knownDuration) timeLabel(durationMs) else "--:--", Modifier.testTag("player:duration"))
            }
        }
        Canvas(
            Modifier.fillMaxWidth()
                .height(48.dp)
                .focusTarget("player:progress", tv || (enabled && durationMs > 0))
                .onSizeChanged { width = it.width.coerceAtLeast(1) }
                .semantics {
                    contentDescription = listOf("播放进度", rangeDescription).filter { it.isNotBlank() }.joinToString("，")
                    if (!enabled || !knownDuration) disabled()
                    progressBarRangeInfo =
                        if (knownDuration) ProgressBarRangeInfo(draft ?: fraction, 0f..1f)
                        else ProgressBarRangeInfo.Indeterminate
                    if (enabled && durationMs > 0)
                        setProgress {
                            currentActions.absolute((it.coerceIn(0f, 1f) * durationMs).toLong())
                            currentActions.commit()
                            true
                        }
                }
                .onFocusChanged { focused = it.isFocused }
                .onPreviewKeyEvent { e ->
                    if (
                        enabled &&
                            durationMs > 0 &&
                            (e.key == Key.DirectionLeft || e.key == Key.DirectionRight)
                    ) {
                        val direction = if (e.key == Key.DirectionLeft) -1 else 1
                        if (e.type == KeyEventType.KeyUp) currentActions.remoteUp(direction)
                        else if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0)
                            currentActions.remoteDown(direction)
                        true
                    } else false
                }
                .focusable(enabled = tv || (enabled && durationMs > 0))
                .pointerInput(durationMs, enabled) {
                    detectTapGestures {
                        if (enabled && durationMs > 0) {
                            currentActions.absolute(
                                ((it.x / width).coerceIn(0f, 1f) * durationMs).toLong()
                            )
                            currentActions.commit()
                        }
                    }
                }
                .pointerInput(durationMs, enabled) {
                    if (enabled && durationMs > 0)
                        detectHorizontalDragGestures(
                            onDragStart = {
                                currentActions.absolute(
                                    ((it.x / width).coerceIn(0f, 1f) * durationMs).toLong()
                                )
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                currentActions.absolute(
                                    ((change.position.x / width).coerceIn(0f, 1f) * durationMs)
                                        .toLong()
                                )
                            },
                            onDragCancel = { currentActions.cancel() },
                            onDragEnd = { currentActions.commit() },
                        )
                }
        ) {
            val y = size.height / 2
            val end = size.width
            val trackHeight = (if (activeFocus || preview != null) 3.dp else 2.dp).toPx()
            val radius = trackHeight / 2

            // 底槽
            drawLine(
                Palette.TrackBackground,
                Offset(radius, y),
                Offset(end - radius, y),
                trackHeight,
                cap = StrokeCap.Round,
            )

            if (!knownDuration) return@Canvas

            // 缓冲进度
            val bufferedEnd = (end * (bufferedMs.toFloat() / durationMs.coerceAtLeast(1))).coerceIn(radius, end - radius)
            if (bufferedEnd > radius) {
                drawLine(
                    canvasMuted.copy(alpha = 0.40f),
                    Offset(radius, y),
                    Offset(bufferedEnd, y),
                    trackHeight,
                    cap = StrokeCap.Round,
                )
            }

            // 当前播放/预览进度
            val currentFrac = (draft ?: fraction).coerceIn(0f, 1f)
            val currentX = (end * currentFrac).coerceIn(radius, end - radius)
            if (currentX > radius) {
                drawLine(
                    canvasText,
                    Offset(radius, y),
                    Offset(currentX, y),
                    trackHeight,
                    cap = StrokeCap.Round,
                )
            }

            // Keep segment highlights inside the main track and below the playhead.
            drawSkipTimeline(skipRanges, durationMs, preview?.targetMs ?: positionMs, y, trackHeight)

            // The playhead shares the neutral, thin focus outline used by buttons.
            if (activeFocus) {
                drawCircle(InteractionStyle.Focus, 8.dp.toPx(), Offset(currentX, y),
                    style = Stroke(InteractionStyle.FocusWidth.toPx()))
                drawCircle(canvasText, 3.5.dp.toPx(), Offset(currentX, y))
            } else if (preview != null) {
                drawCircle(canvasText.copy(alpha = 0.40f), 7.dp.toPx(), Offset(currentX, y))
                drawCircle(canvasText, 4.5.dp.toPx(), Offset(currentX, y))
            } else {
                drawCircle(canvasText, 4.dp.toPx(), Offset(currentX, y))
            }
        }
    }
}
