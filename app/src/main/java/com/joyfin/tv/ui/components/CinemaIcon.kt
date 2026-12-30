package com.joyfin.tv.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import kotlinx.coroutines.delay

@Composable
fun CinemaClock() {
    var time by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L * 60 - time % (1000L * 60))
            time = System.currentTimeMillis()
        }
    }
    Text(DateFormat.format("HH:mm", time).toString(), fontSize = 12.sp, color = CinemaMuted)
}

@Composable
fun CinemaIcon(name: String, modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    Canvas(modifier) {
        fun point(horizontal: Float, vertical: Float) =
            Offset(size.width * horizontal, size.height * vertical)
        fun line(startX: Float, startY: Float, endX: Float, endY: Float) =
            drawLine(
                color,
                point(startX, startY),
                point(endX, endY),
                size.width * .075f,
                cap = StrokeCap.Round,
            )
        fun ring(horizontal: Float, vertical: Float, radius: Float) =
            drawCircle(
                color,
                size.width * radius,
                point(horizontal, vertical),
                style = Stroke(size.width * .075f),
            )
        when (name) {
            "search" -> {
                ring(.43f, .43f, .27f)
                line(.63f, .63f, .88f, .88f)
            }
            "settings" -> {
                line(.15f, .27f, .85f, .27f)
                line(.15f, .73f, .85f, .73f)
                drawCircle(color, size.width * .12f, point(.36f, .27f))
                drawCircle(color, size.width * .12f, point(.63f, .73f))
            }
            "brand" -> {
                val triangle =
                    Path().apply {
                        moveTo(size.width * .4f, size.height * .13f)
                        lineTo(size.width * .87f, size.height * .4f)
                        lineTo(size.width * .4f, size.height * .68f)
                        close()
                    }
                drawPath(triangle, color)
                drawArc(
                    color,
                    19f,
                    151f,
                    false,
                    point(.08f, .1f),
                    Size(size.width * .86f, size.height * .81f),
                    style = Stroke(size.width * .065f, cap = StrokeCap.Round),
                )
            }
        }
    }
}
