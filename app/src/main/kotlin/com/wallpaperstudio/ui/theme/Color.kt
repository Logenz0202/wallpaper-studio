package com.wallpaperstudio.ui.theme

import androidx.compose.ui.graphics.Color

// Warm graphite greys with an orange accent, matching PathWise (converted from its OKLCH values).
// Blue, orange's complement, marks selection. Layout frames stay neutral so the wallpaper preview
// isn't coloured by the app around it.
val Graphite = Color(0xFF100E0D) // app background — oklch(0.165 0.004 60)
val GraphiteRaised = Color(0xFF191715) // panels, cards — oklch(0.205 0.005 60)
val GraphiteHigh = Color(0xFF1E1B19) // dialogs, elevated — oklch(0.225 0.006 60)
val GraphiteHighest = Color(0xFF262321) // pressed, highest — oklch(0.26 0.006 60)
val Hairline = Color(0xFF2C2825) // 1dp outlines — oklch(0.28 0.008 60)
val Chalk = Color(0xFFF3F1EF) // primary text — oklch(0.96 0.004 80)
val Ash = Color(0xFFA39D98) // secondary text, icons — oklch(0.7 0.01 70)

/** Neutral fill of an empty layout frame. */
val FrameEmpty = Color(0xFF262321)

/** The accent: buttons, active tabs, sliders. oklch(0.72 0.18 50) */
val Orange = Color(0xFFFA7C20)
val OnOrange = Color(0xFF211209) // near-black: white on orange fails contrast
val OrangeContainer = Color(0xFF482612) // tonal buttons — oklch(0.31 0.06 50)

/** Orange's complement (hue 50 + 180), for selection. oklch(0.72 0.142 230) */
val Sky = Color(0xFF0BB4EC)
val OnSky = Color(0xFF061821)
val SkyContainer = Color(0xFF093B4E) // selected frame fill — oklch(0.33 0.06 230)
