package com.wallpaperstudio.core.model

/**
 * Configuration for the home screen preview overlay in the editor.
 */
data class HomeScreenMockupConfig(
    val showClock: Boolean = true,
    val showAppIcons: Boolean = true,
    val showSearchBar: Boolean = true,
    val showStatusBar: Boolean = true,
    val overlayAlpha: Float = 0.85f,
    val clockFormat: ClockStyle = ClockStyle.DIGITAL_LARGE
)

enum class ClockStyle {
    DIGITAL_LARGE,
    DIGITAL_COMPACT,
    ANALOG
}
