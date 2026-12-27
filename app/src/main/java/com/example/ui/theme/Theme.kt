package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

@Composable
fun StressResetTheme(
    accentColor: Color = AccentRiverside,
    content: @Composable () -> Unit,
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 700),
        label = "scene_accent",
    )

    val colorScheme = darkColorScheme(
        primary = animatedAccent,
        onPrimary = ObsidianBg,
        primaryContainer = animatedAccent.copy(alpha = 0.2f),
        onPrimaryContainer = MistWhite,
        secondary = MistSecondary,
        onSecondary = ObsidianBg,
        background = ObsidianBg,
        onBackground = MistWhite,
        surface = GlassSurface,
        onSurface = MistWhite,
        surfaceVariant = GlassSurfaceElevated,
        onSurfaceVariant = MistSecondary,
        outline = GlassBorder,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StressResetTypography,
        content = content,
    )
}
