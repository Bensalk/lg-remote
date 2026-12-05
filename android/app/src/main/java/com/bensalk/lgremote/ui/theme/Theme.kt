package com.bensalk.lgremote.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.bensalk.lgremote.data.AppTheme
import com.bensalk.lgremote.tv.TvManager

/**
 * Mutable color palette — updated by LgTheme on every recomposition so all
 * screens automatically reflect the active theme without any import changes.
 */
object Lg {
    var Bg         = Color(0xFF0E0F11)
    var Surface    = Color(0xFF17181C)
    var Key        = Color(0xFF24262B)
    var KeyPressed = Color(0xFF383B43)
    var Text       = Color(0xFFEDEDF0)
    var Dim        = Color(0xFF8B8D94)
    var Faint      = Color(0xFF55575E)
    var Red        = Color(0xFFA50034)
    var RedPressed = Color(0xFF7D0027)
    var Accent     = Color(0xFFE0245E)
    var Green      = Color(0xFF22C55E)
    var Amber      = Color(0xFFF59E0B)
}

private fun applyDark() {
    Lg.Bg         = Color(0xFF0E0F11)
    Lg.Surface    = Color(0xFF17181C)
    Lg.Key        = Color(0xFF24262B)
    Lg.KeyPressed = Color(0xFF383B43)
    Lg.Text       = Color(0xFFEDEDF0)
    Lg.Dim        = Color(0xFF8B8D94)
    Lg.Faint      = Color(0xFF55575E)
    Lg.Red        = Color(0xFFA50034)
    Lg.RedPressed = Color(0xFF7D0027)
    Lg.Accent     = Color(0xFFE0245E)
    Lg.Green      = Color(0xFF22C55E)
    Lg.Amber      = Color(0xFFF59E0B)
}

private fun applyLight() {
    Lg.Bg         = Color(0xFFF5F5F7)
    Lg.Surface    = Color(0xFFFFFFFF)
    Lg.Key        = Color(0xFFE8E8EC)
    Lg.KeyPressed = Color(0xFFD0D0D8)
    Lg.Text       = Color(0xFF111113)
    Lg.Dim        = Color(0xFF6B6D75)
    Lg.Faint      = Color(0xFFB0B2BB)
    Lg.Red        = Color(0xFFB0003A)
    Lg.RedPressed = Color(0xFF880030)
    Lg.Accent     = Color(0xFFCC1A52)
    Lg.Green      = Color(0xFF16A34A)
    Lg.Amber      = Color(0xFFD97706)
}

@Composable
fun LgTheme(content: @Composable () -> Unit) {
    val settings by TvManager.settings.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.theme) {
        AppTheme.Dark   -> true
        AppTheme.Light  -> false
        AppTheme.System -> systemDark
    }

    // Push colors into Lg object so every screen reads the right values
    SideEffect { if (useDark) applyDark() else applyLight() }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary              = Lg.Accent,
            onPrimary            = Color.White,
            secondary            = Lg.Accent,
            onSecondary          = Color.White,
            background           = Lg.Bg,
            onBackground         = Lg.Text,
            surface              = Lg.Surface,
            onSurface            = Lg.Text,
            surfaceVariant       = Lg.Key,
            onSurfaceVariant     = Lg.Dim,
            surfaceContainer     = Lg.Surface,
            surfaceContainerHigh = Lg.Key,
            surfaceContainerLow  = Lg.Surface,
            outline              = Lg.Faint,
        )
    } else {
        lightColorScheme(
            primary              = Lg.Accent,
            onPrimary            = Color.White,
            secondary            = Lg.Accent,
            onSecondary          = Color.White,
            background           = Lg.Bg,
            onBackground         = Lg.Text,
            surface              = Lg.Surface,
            onSurface            = Lg.Text,
            surfaceVariant       = Lg.Key,
            onSurfaceVariant     = Lg.Dim,
            surfaceContainer     = Lg.Surface,
            surfaceContainerHigh = Lg.Key,
            surfaceContainerLow  = Lg.Surface,
            outline              = Lg.Faint,
        )
    }

    MaterialTheme(colorScheme = colorScheme, content = content)
}
