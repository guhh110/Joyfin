package com.guhh.joyfin.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object CinemaLayout {
    val headerHeight = 81.dp
    val homeHeroHeight = 352.dp
    val horizontalInset = 48.dp
    val verticalInset = 27.dp
    val gap = 16.dp
}

val LocalFocusMotion = staticCompositionLocalOf { true }

@Composable
fun JoyfinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme =
            darkColorScheme(
                primary = Color(0xFFF6F6F7),
                onPrimary = Color(0xFF131316),
                background = Color(0xFF0A0A0C),
                surface = Color(0xFF18181D),
                onSurface = Color(0xFFF6F6F7),
            )
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                content()
            }
        }
    }
}
