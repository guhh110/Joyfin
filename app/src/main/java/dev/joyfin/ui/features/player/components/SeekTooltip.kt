package dev.joyfin.ui.features.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import dev.joyfin.ui.components.ArtworkText as Text
import dev.joyfin.playback.SeekPreviewState
import dev.joyfin.ui.components.*
import dev.joyfin.ui.theme.Palette
import kotlin.math.abs

@Composable
fun SeekTooltip(state: SeekPreviewState, modifier: Modifier = Modifier) {
    val delta = "${if (state.deltaMs < 0) "−" else "+"}${abs(state.deltaMs) / 1000}s"
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier
            .testTag("seek-preview")
            .semantics(mergeDescendants = true) {
                contentDescription = "${if (state.active) "预览" else "已跳转"}，${timeLabel(state.targetMs)}，${if (state.deltaMs < 0) "后退" else "前进"} ${abs(state.deltaMs) / 1000} 秒"
            }
            .background(Palette.Background.copy(alpha = .82f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        val target = timeLabel(state.targetMs)
        val targetWidth = measurer.measure(AnnotatedString(target), TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium)).size.width
        val deltaWidth = measurer.measure(AnnotatedString(delta), TextStyle(fontSize = 14.sp)).size.width
        val stacked = with(LocalDensity.current) { targetWidth + deltaWidth + 10.dp.toPx() > maxWidth.toPx() }
        val values: @Composable () -> Unit = {
            Text(target, Modifier.testTag("seek:target"), color = Palette.Text,
                fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(delta, Modifier.testTag("seek:delta"), color = Palette.Muted, fontSize = 14.sp, maxLines = 1)
        }
        if (stacked) Column { values() }
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { values() }
    }
}
