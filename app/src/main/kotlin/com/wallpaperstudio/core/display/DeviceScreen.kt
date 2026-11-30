package com.wallpaperstudio.core.display

import android.app.Activity
import android.content.res.Resources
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
    return CanvasSpec(
      width = min(w, h),
      height = max(w, h),
      cornerRadius = cornerRadius(activity),
      homeZoom = homeScreenZoom(),
    )
  }

  /**
   * The system's wallpaper zoom (`config_wallpaperMaxScale`): since Android 11 stock home screens
   * show the wallpaper this much larger so it can zoom out behind the app drawer. 1 when the
   * phone doesn't say, or before Android 11.
   */
  fun homeScreenZoom(): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return 1f
    val res = Resources.getSystem()
    @Suppress("DiscouragedApi")
    val id = res.getIdentifier("config_wallpaperMaxScale", "dimen", "android")
    if (id == 0) return 1f
    return runCatching { res.getFloat(id) }.getOrDefault(1f).coerceIn(1f, MAX_HOME_ZOOM)
  }

  /** Anything above this would be a misread, not a real zoom effect. */
  private const val MAX_HOME_ZOOM = 1.5f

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
