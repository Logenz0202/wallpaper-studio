package com.wallpaperstudio.domain.photo

import com.wallpaperstudio.core.model.PhotoTransform
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoFramingTest {
  private val eps = 1e-4f

  // A landscape photo (3:2) in a tall cell (1:2): at zoom 1 it is 3x as wide as the cell.
  private val cellW = 100f
  private val cellH = 200f
  private val imgW = 1800f
  private val imgH = 1200f

  @Test
  fun zoomCannotGoBelowCoveringTheCell() {
    val t = PhotoFraming.clamp(PhotoTransform("x", scale = 0.3f), cellW, cellH, imgW, imgH)
    assertEquals(1f, t.scale, eps)
  }

  @Test
  fun panIsLimitedSoTheCellStaysCovered() {
    // Photo is 3 cells wide: its centre may move 1 cell width either way, but not vertically.
    val t = PhotoFraming.clamp(PhotoTransform("x", panOffsetX = 5f, panOffsetY = 5f), cellW, cellH, imgW, imgH)
    assertEquals(1f, t.panOffsetX, eps)
    assertEquals(0f, t.panOffsetY, eps)
  }

  @Test
  fun zoomingInAllowsPanningBothWays() {
    val t = PhotoFraming.clamp(PhotoTransform("x", scale = 2f, panOffsetX = -9f, panOffsetY = 9f), cellW, cellH, imgW, imgH)
    assertEquals(-2.5f, t.panOffsetX, eps) // (3 * 2 - 1) / 2
    assertEquals(0.5f, t.panOffsetY, eps) // (1 * 2 - 1) / 2
  }

  @Test
  fun dragMovesThePhotoWithTheFinger() {
    val t = PhotoFraming.applyGesture(PhotoTransform("x"), cellW, cellH, imgW, imgH, 0f, 0f, panX = 30f, panY = 0f, zoom = 1f)
    assertEquals(0.3f, t.panOffsetX, eps)
  }

  @Test
  fun pinchZoomKeepsThePointUnderTheFingers() {
    // Zoom 2x around a point 40px right of centre: that point must not move.
    val start = PhotoTransform("x")
    val t = PhotoFraming.applyGesture(start, cellW, cellH, imgW, imgH, 40f, 0f, 0f, 0f, zoom = 2f)
    assertEquals(2f, t.scale, eps)
    assertEquals(-0.4f, t.panOffsetX, eps) // photo centre moved 40px left
  }

  // Regression: when the photo exactly covers one side, rounding could make the allowed pan a tiny
  // negative number (around -3E-8), and coerceIn threw "Cannot coerce value to an empty range".
  @Test
  fun photoThatExactlyFitsOneSide_neverGivesAnEmptyPanRange() {
    for (cw in 100..1200 step 7) {
      for (ch in 150..2400 step 13) {
        for (iw in listOf(397, 640, 1013, 1500, 3999)) {
          val cellW = cw + 0.37f
          val cellH = ch + 0.61f
          // Same aspect as the cell, as after the exporter loads a downscaled copy.
          val imgW = iw.toFloat()
          val imgH = imgW * cellH / cellW
          val t = PhotoFraming.clamp(PhotoTransform("x", panOffsetX = 0.2f, panOffsetY = -0.2f), cellW, cellH, imgW, imgH)
          assertEquals(0f, t.panOffsetX, eps)
          assertEquals(0f, t.panOffsetY, eps)
        }
      }
    }
  }
}
