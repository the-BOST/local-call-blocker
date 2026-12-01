package com.localcallblocker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Fixed dark identity. We ignore the system light/dark setting on purpose:
// Local Call Blocker is dark-only, no Material You dynamic color.
private val AppColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = OnBackground,
    primaryContainer = PrimaryDim,
    onPrimaryContainer = OnBackground,
    secondary = Warning,
    error = Danger,
    onError = OnBackground,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnBackground,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = OnMuted,
    outline = Outline,
)

@Composable
fun LocalCallBlockerTheme(
    // Parameter kept for test/preview overrides; production is always dark.
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = AppTypography,
        content = content,
    )
}
