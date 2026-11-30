package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/** The wallpaper's pixel size and background. */
@Serializable
data class CanvasSpec(
  val width: Int = 1080,
  val height: Int = 2400,
  /** ARGB colour shown where there are no photos. */
  val backgroundColor: Long = 0xFF000000,
  /** Display corner radius in canvas pixels (0 = unknown); previews scale it with the canvas. */
  val cornerRadius: Float = 0f,
  /**
   * How much the phone enlarges the wallpaper on its home screen (stock Android: 1.1, so it can
   * zoom out when the app drawer opens). 1 = shown as is.
   */
  val homeZoom: Float = 1f,
) {
  val aspectRatio: Float
    get() = if (height > 0) width.toFloat() / height.toFloat() else 9f / 20f
}
