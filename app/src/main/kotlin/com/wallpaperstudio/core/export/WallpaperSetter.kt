package com.wallpaperstudio.core.export

import android.app.WallpaperManager
import android.content.Context
import com.wallpaperstudio.core.model.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Which screen(s) a wallpaper is applied to. */
enum class WallpaperTarget(val label: String) {
  HOME("Home screen"),
  LOCK("Lock screen"),
  BOTH("Home and lock screens"),
}

/**
 * One image to apply: rendered with [homeZoom] undone (1 = as edited) and set on the home and/or
 * lock screen.
 */
internal data class WallpaperPass(val home: Boolean, val lock: Boolean, val homeZoom: Float)

/**
 * The images needed for [target]. Only the home screen zooms the wallpaper, so the lock screen
 * gets the design as edited; with no zoom to undo, home and lock can share one image.
 */
internal fun wallpaperPasses(target: WallpaperTarget, homeZoom: Float): List<WallpaperPass> {
  val zoomed = homeZoom > 1f
  return when (target) {
    WallpaperTarget.HOME -> listOf(WallpaperPass(home = true, lock = false, homeZoom = homeZoom))
    WallpaperTarget.LOCK -> listOf(WallpaperPass(home = false, lock = true, homeZoom = 1f))
    WallpaperTarget.BOTH ->
      if (zoomed) {
        listOf(
          WallpaperPass(home = true, lock = false, homeZoom = homeZoom),
          WallpaperPass(home = false, lock = true, homeZoom = 1f),
        )
      } else {
        listOf(WallpaperPass(home = true, lock = true, homeZoom = 1f))
      }
  }
}

/** Applies a finished project as the phone's wallpaper. */
fun interface WallpaperSetter {
  /** [options]' home zoom is undone for the home screen only. */
  suspend fun set(project: Project, options: ExportOptions, target: WallpaperTarget)
}

/** Sets the wallpaper straight through [WallpaperManager]; nothing is saved to the gallery. */
class SystemWallpaperSetter(
  private val context: Context,
  private val renderer: GalleryWallpaperExporter,
) : WallpaperSetter {

  override suspend fun set(project: Project, options: ExportOptions, target: WallpaperTarget) {
    val manager = WallpaperManager.getInstance(context)
    for (pass in wallpaperPasses(target, options.homeZoom)) {
      val bitmap = renderer.render(project, options.copy(homeZoom = pass.homeZoom))
      try {
        var which = 0
        if (pass.home) which = which or WallpaperManager.FLAG_SYSTEM
        if (pass.lock) which = which or WallpaperManager.FLAG_LOCK
        withContext(Dispatchers.IO) { manager.setBitmap(bitmap, null, true, which) }
      } finally {
        bitmap.recycle()
      }
    }
  }
}
