package com.clipone.app.core

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object Palette {
    val Background = Color(0xFF0B0B10)
    val Panel = Color(0xFF15151D)
    val PanelElevated = Color(0xFF1C1C26)
    val Accent = Color(0xFFB8F53D)
    val AccentOn = Color(0xFF0B0B10)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA7A7B3)
    val Hairline = Color(0x14FFFFFF) // rgba(255,255,255,0.08)
    val Danger = Color(0xFFFF5A5F)
}

object Dimens {
    val cardRadius = 20.dp
    val touchTarget = 48.dp
}

private val Scheme = darkColorScheme(
    background = Palette.Background,
    surface = Palette.Panel,
    surfaceVariant = Palette.PanelElevated,
    primary = Palette.Accent,
    onPrimary = Palette.AccentOn,
    secondary = Palette.PanelElevated,
    onSecondary = Palette.TextPrimary,
    onBackground = Palette.TextPrimary,
    onSurface = Palette.TextPrimary,
    outline = Palette.Hairline,
    error = Palette.Danger
)

@Composable
fun ClipOneTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}

fun cardShape() = RoundedCornerShape(Dimens.cardRadius)
