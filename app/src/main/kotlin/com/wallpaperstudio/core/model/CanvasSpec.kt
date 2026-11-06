package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/**
 * Defines the target wallpaper dimensions, aspect ratio, and background styling.
 */
@Serializable
data class CanvasSpec(
    val width: Int = 1080,
    val height: Int = 2400,
    val backgroundColor: Long = 0xFF121212, // Hex Color ARGB
    val cornerRadius: Float = 0f
) {
    val aspectRatio: Float
        get() = if (height > 0) width.toFloat() / height.toFloat() else 9f / 20f
}
