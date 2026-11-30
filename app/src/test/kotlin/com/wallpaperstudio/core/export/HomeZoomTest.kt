package com.wallpaperstudio.core.export

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeZoomTest {

  /** Where a design point lands: shrunk around the centre by the export, then zoomed by the phone. */
  private fun onHomeScreen(point: Float, centre: Float, homeZoom: Float): Float {
    val exported = centre + (point - centre) * designScale(homeZoom)
    return centre + (exported - centre) * homeZoom
  }

  @Test
  fun exportShrink_cancelsTheHomeScreenZoom() {
    for (zoom in listOf(1f, 1.05f, 1.1f, 1.25f)) {
      for (x in listOf(0f, 33f, 540f, 1046f, 1080f)) {
        assertEquals("x=$x at zoom $zoom", x, onHomeScreen(x, centre = 540f, homeZoom = zoom), 1e-3f)
      }
    }
  }

  @Test
  fun noZoom_leavesTheDesignAlone() {
    assertEquals(1f, designScale(1f))
    assertEquals(1f, designScale(0.9f)) // never enlarge: a zoom below 1 is a misread
  }

  @Test
  fun stockAndroidZoom_shrinksTheDesignBy10Percent() {
    assertEquals(1f / 1.1f, designScale(1.1f), 1e-6f)
  }
}
