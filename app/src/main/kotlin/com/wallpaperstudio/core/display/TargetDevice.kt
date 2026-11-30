package com.wallpaperstudio.core.display

import android.app.Activity
import com.wallpaperstudio.core.model.CanvasSpec

/**
 * The screen wallpapers are designed for. Every layout, preview and export uses this canvas, so a
 * wallpaper always has exactly the target phone's wallpaper ratio and resolution.
 */
sealed interface TargetDevice {
  fun canvasSpec(activity: Activity): CanvasSpec

  /** A specific phone, regardless of which device the app runs on. */
  data class Fixed(val name: String, val canvas: CanvasSpec) : TargetDevice {
    override fun canvasSpec(activity: Activity) = canvas
  }

  /** Whatever phone the app is running on. */
  data object ThisPhone : TargetDevice {
    override fun canvasSpec(activity: Activity) = DeviceScreen.canvasSpec(activity)
  }

  companion object {
    /** Samsung Galaxy A56 5G: 6.7" FHD+, 1080 × 2340 (19.5:9). */
    val GalaxyA56 = Fixed("Galaxy A56 5G", CanvasSpec(width = 1080, height = 2340))

    /**
     * Current target: the phone the app runs on, so an export is exactly its screen and sets as a
     * wallpaper with nothing to scroll or crop. Use a [Fixed] device to design for another phone.
     */
    val current: TargetDevice = ThisPhone
  }
}
