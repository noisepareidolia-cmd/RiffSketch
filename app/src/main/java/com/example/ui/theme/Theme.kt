package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val SketchPaperColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = PaperSurface,
    primaryContainer = PaperMuted,
    onPrimaryContainer = InkBlack,
    secondary = InkCharcoal,
    onSecondary = PaperSurface,
    secondaryContainer = PlayheadHighlight,
    onSecondaryContainer = InkBlack,
    tertiary = AccentRust,
    onTertiary = PaperSurface,
    background = PaperBackground,
    onBackground = InkBlack,
    surface = PaperSurface,
    onSurface = InkBlack,
    surfaceVariant = PaperMuted,
    onSurfaceVariant = InkMuted,
    outline = InkBlack,
    outlineVariant = PaperLine
)

@Composable
fun RiffSketchTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SketchPaperColorScheme,
        typography = Typography,
        content = content
    )
}
