package com.wallpaperstudio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme =
  darkColorScheme(
    primary = Orange,
    onPrimary = OnOrange,
    primaryContainer = OrangeContainer,
    onPrimaryContainer = Orange,
    secondary = Ash,
    onSecondary = Graphite,
    secondaryContainer = OrangeContainer,
    onSecondaryContainer = Orange,
    tertiary = Sky,
    onTertiary = OnSky,
    tertiaryContainer = SkyContainer,
    onTertiaryContainer = Sky,
    background = Graphite,
    onBackground = Chalk,
    surface = Graphite,
    onSurface = Chalk,
    surfaceVariant = FrameEmpty,
    onSurfaceVariant = Ash,
    surfaceContainerLowest = Graphite,
    surfaceContainerLow = GraphiteRaised,
    surfaceContainer = GraphiteRaised,
    surfaceContainerHigh = GraphiteHigh,
    surfaceContainerHighest = GraphiteHighest,
    outline = Ash,
    outlineVariant = Hairline,
  )

/** The app is dark-only by design: wallpapers are previewed the way they're seen on a home screen. */
@Composable
fun WallpaperStudioTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = DarkColorScheme, typography = Typography, content = content)
}
