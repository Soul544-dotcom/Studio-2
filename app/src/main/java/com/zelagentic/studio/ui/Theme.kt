package com.zelagentic.studio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Dark palette: #0A0E1A background with Emerald (#00E5A0) and Purple (#7C4DFF) accents.
val ZelBackground = Color(0xFF0A0E1A)
val ZelSurface = Color(0xFF111827)
val ZelSurfaceVariant = Color(0xFF1B2440)
val ZelEmerald = Color(0xFF00E5A0)
val ZelPurple = Color(0xFF7C4DFF)
val ZelTextPrimary = Color(0xFFE8ECF5)
val ZelTextSecondary = Color(0xFF8A94AD)
val ZelError = Color(0xFFFF5470)
val ZelWarning = Color(0xFFFFC857)
val ZelOutline = Color(0xFF2A3350)

private val ZelDarkColors = darkColorScheme(
    primary = ZelEmerald,
    onPrimary = ZelBackground,
    secondary = ZelPurple,
    onSecondary = Color.White,
    tertiary = ZelPurple,
    onTertiary = Color.White,
    background = ZelBackground,
    onBackground = ZelTextPrimary,
    surface = ZelSurface,
    onSurface = ZelTextPrimary,
    surfaceVariant = ZelSurfaceVariant,
    onSurfaceVariant = ZelTextSecondary,
    outline = ZelOutline,
    error = ZelError,
    onError = Color.White
)

@Composable
fun ZelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZelDarkColors,
        content = content
    )
}
