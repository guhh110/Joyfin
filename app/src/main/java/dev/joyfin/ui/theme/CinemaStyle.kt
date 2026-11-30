package dev.joyfin.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** TV surfaces share the stage's materials, without sharing its spatial navigation. */
object CinemaStyle {
    val Background = Color(0xFF020204)
    val Surface = Color(0xFF0E1418)
    val Muted = InteractionStyle.Secondary
    val Accent = InteractionStyle.Selection
    val CardCorner = 8.dp
    val PanelCorner = 12.dp
    val Gutter = 32.dp
}
