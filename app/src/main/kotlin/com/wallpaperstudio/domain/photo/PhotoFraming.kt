package com.wallpaperstudio.domain.photo

import com.wallpaperstudio.core.model.PhotoTransform
import kotlin.math.max

/**
 * Which part of a photo shows in its cell.
 *
 * The photo always covers the whole cell (no gaps): at zoom 1 it is just large enough to cover it,
 * and zooming in shows a smaller part in more detail. The pan offsets (fractions of the cell size)
 * may only move the photo as far as keeps the cell covered, so the visible part always lies inside
 * the photo.
 */
object PhotoFraming {
  const val MAX_ZOOM = 5f

  /** Photo size relative to the cell (1 = same size) at [zoom]. */
  fun relativeSize(cellW: Float, cellH: Float, imageW: Float, imageH: Float, zoom: Float): Pair<Float, Float> {
    val cover = max(cellW / imageW, cellH / imageH)
    return (imageW * cover * zoom / cellW) to (imageH * cover * zoom / cellH)
  }

  /** Bring a transform back within the rules for this cell and photo. */
  fun clamp(t: PhotoTransform, cellW: Float, cellH: Float, imageW: Float, imageH: Float): PhotoTransform {
    if (cellW <= 0f || cellH <= 0f || imageW <= 0f || imageH <= 0f) return t
    val zoom = t.scale.coerceIn(1f, MAX_ZOOM)
    val (w, h) = relativeSize(cellW, cellH, imageW, imageH, zoom)
    // Never below 0: when the photo exactly covers a side, rounding can leave w or h a hair under
    // 1, which would make the pan range empty.
    val maxX = max(0f, (w - 1f) / 2f)
    val maxY = max(0f, (h - 1f) / 2f)
    return t.copy(scale = zoom, panOffsetX = t.panOffsetX.coerceIn(-maxX, maxX), panOffsetY = t.panOffsetY.coerceIn(-maxY, maxY))
  }

  /**
   * Apply one step of a pinch/drag gesture. [centroidX]/[centroidY] are the gesture centre and
   * [panX]/[panY] the movement, in pixels relative to the cell's centre; zooming keeps the point
   * under the fingers in place.
   */
  fun applyGesture(
    t: PhotoTransform,
    cellW: Float,
    cellH: Float,
    imageW: Float,
    imageH: Float,
    centroidX: Float,
    centroidY: Float,
    panX: Float,
    panY: Float,
    zoom: Float,
  ): PhotoTransform {
    val newZoom = (t.scale * zoom).coerceIn(1f, MAX_ZOOM)
    val z = newZoom / t.scale
    val x = centroidX + (t.panOffsetX * cellW - centroidX) * z + panX
    val y = centroidY + (t.panOffsetY * cellH - centroidY) * z + panY
    return clamp(t.copy(scale = newZoom, panOffsetX = x / cellW, panOffsetY = y / cellH), cellW, cellH, imageW, imageH)
  }
}
