package dev.joyfin.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

@Composable
internal fun rememberArtworkIconPaint(enabled: Boolean): android.graphics.Paint? = remember(enabled) {
    if (enabled) android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) else null
}

/** Same short glyph shadow for app icons and the player's custom transport paths. */
internal fun DrawScope.drawArtworkIconPath(
    path: Path,
    color: Color,
    paint: android.graphics.Paint?,
    style: DrawStyle,
    coordinateScale: Float = 1f,
) {
    if (paint == null) {
        drawPath(path, color, style = style)
        return
    }
    paint.color = color.toArgb()
    paint.style = if (style is Stroke) android.graphics.Paint.Style.STROKE else android.graphics.Paint.Style.FILL
    if (style is Stroke) {
        paint.strokeWidth = style.width
        paint.strokeCap = when (style.cap) {
            StrokeCap.Round -> android.graphics.Paint.Cap.ROUND
            StrokeCap.Square -> android.graphics.Paint.Cap.SQUARE
            else -> android.graphics.Paint.Cap.BUTT
        }
        paint.strokeJoin = when (style.join) {
            StrokeJoin.Round -> android.graphics.Paint.Join.ROUND
            StrokeJoin.Bevel -> android.graphics.Paint.Join.BEVEL
            else -> android.graphics.Paint.Join.MITER
        }
        paint.strokeMiter = style.miter
    }
    paint.setShadowLayer(1.3.dp.toPx() / coordinateScale, 0f, .75.dp.toPx() / coordinateScale,
        Color.Black.copy(alpha = .55f * color.alpha).toArgb())
    drawIntoCanvas { it.nativeCanvas.drawPath(path.asAndroidPath(), paint) }
}
