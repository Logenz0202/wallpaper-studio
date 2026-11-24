package com.wallpaperstudio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme =
  darkColorScheme(
    primary = Snow,
    onPrimary = Ink,
    primaryContainer = InkHigh,
    onPrimaryContainer = Snow,
    secondary = Mist,
    onSecondary = Ink,
    background = Ink,
    onBackground = Snow,
    surface = Ink,
    onSurface = Snow,
    surfaceVariant = FrameEmpty,
    onSurfaceVariant = Mist,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = InkRaised,
    surfaceContainer = InkRaised,
    surfaceContainerHigh = InkHigh,
    surfaceContainerHighest = InkHigh,
    outline = Mist,
    outlineVariant = Hairline,
  )

/** The app is dark-only by design: wallpapers are previewed the way they're seen on a home screen. */
@Composable
fun WallpaperStudioTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = DarkColorScheme, typography = Typography, content = content)
}
