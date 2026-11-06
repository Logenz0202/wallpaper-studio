package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/**
 * Normalized rectangle representing position and dimensions relative to the canvas (0.0 to 1.0).
 */
@Serializable
data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

/**
 * An independent container in a composition.
 * Layout geometry is decoupled from assigned photos so photos can be swapped without altering frame bounds.
 */
@Serializable
data class Frame(
    val id: String,
    val bounds: NormalizedRect,
    val cornerRadiusNormalized: Float = 0.02f,
    val rotationDegrees: Float = 0f,
    val zIndex: Int = 0,
    val borderWidth: Float = 0f,
    val borderColor: Long = 0xFFFFFFFF,
    val isLocked: Boolean = false
)
