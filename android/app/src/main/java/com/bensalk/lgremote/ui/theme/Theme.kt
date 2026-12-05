package com.bensalk.lgremote.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Lg {
    val Bg = Color(0xFF0E0F11)
    val Surface = Color(0xFF17181C)
    val Key = Color(0xFF24262B)
    val KeyPressed = Color(0xFF383B43)
    val Text = Color(0xFFEDEDF0)
    val Dim = Color(0xFF8B8D94)
    val Faint = Color(0xFF55575E)
    val Red = Color(0xFFA50034)
    val RedPressed = Color(0xFF7D0027)
    val Accent = Color(0xFFE0245E)
    val Green = Color(0xFF22C55E)
    val Amber = Color(0xFFF59E0B)
}

@Composable
fun LgTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Lg.Accent,
            onPrimary = Color.White,
            secondary = Lg.Accent,
            onSecondary = Color.White,
            background = Lg.Bg,
            onBackground = Lg.Text,
            surface = Lg.Surface,
            onSurface = Lg.Text,
            surfaceVariant = Lg.Key,
            onSurfaceVariant = Lg.Dim,
            surfaceContainer = Lg.Surface,
            surfaceContainerHigh = Lg.Key,
            surfaceContainerLow = Lg.Surface,
            outline = Lg.Faint,
        ),
        content = content,
    )
}
