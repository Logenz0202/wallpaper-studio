package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/**
 * Defines the target wallpaper dimensions, aspect ratio, and background styling.
 */
@Serializable
data class CanvasSpec(
    val width: Int = 1080,
    val height: Int = 2400,
    val backgroundColor: Long = 0xFF000000, // Hex Color ARGB
    /** Display corner radius in canvas pixels (0 = unknown); previews scale it with the canvas. */
    val cornerRadius: Float = 0f
) {
    val aspectRatio: Float
        get() = if (height > 0) width.toFloat() / height.toFloat() else 9f / 20f
}
