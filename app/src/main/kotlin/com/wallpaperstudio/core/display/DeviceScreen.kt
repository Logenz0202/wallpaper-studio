package com.wallpaperstudio.core.display

import android.app.Activity
import android.os.Build
import android.util.DisplayMetrics
import android.view.RoundedCorner
import com.wallpaperstudio.core.model.CanvasSpec
import kotlin.math.max
import kotlin.math.min

/** Reads the physical screen this app runs on, so canvases are true scaled-down copies of it. */
object DeviceScreen {

  /** Full-screen resolution in portrait (wallpapers are portrait) plus the display's corner radius. */
  fun canvasSpec(activity: Activity): CanvasSpec {
    val (w, h) = fullScreenSize(activity)
    return CanvasSpec(width = min(w, h), height = max(w, h), cornerRadius = cornerRadius(activity))
  }

  private fun fullScreenSize(activity: Activity): Pair<Int, Int> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = activity.windowManager.maximumWindowMetrics.bounds
      bounds.width() to bounds.height()
    } else {
      val metrics = DisplayMetrics()
      @Suppress("DEPRECATION") activity.windowManager.defaultDisplay.getRealMetrics(metrics)
      metrics.widthPixels to metrics.heightPixels
    }

  private fun cornerRadius(activity: Activity): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0f
    val display = activity.display ?: return 0f
    return display.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f
  }
}
