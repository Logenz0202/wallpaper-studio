package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/** Normalized rectangle representing position and dimensions relative to the canvas (0.0 to 1.0). */
@Serializable
data class NormalizedRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
  val width: Float
    get() = right - left

  val height: Float
    get() = bottom - top
}

/**
 * An independent container in a composition. Layout geometry is decoupled from assigned photos so
 * photos can be swapped without altering frame bounds.
 */
@Serializable
data class Frame(
  val id: String,
  val bounds: NormalizedRect,
  /** Corner radius as a fraction of canvas width. */
  val cornerRadiusNormalized: Float = 0.02f,
  val rotationDegrees: Float = 0f,
  val zIndex: Int = 0,
)
