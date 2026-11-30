package com.wallpaperstudio

import android.content.Context
import com.wallpaperstudio.core.export.GalleryWallpaperExporter
import com.wallpaperstudio.core.export.SystemWallpaperSetter
import com.wallpaperstudio.core.export.WallpaperExporter
import com.wallpaperstudio.core.export.WallpaperSetter
import com.wallpaperstudio.core.model.CanvasSpec
import com.wallpaperstudio.data.ExportPreferences
import com.wallpaperstudio.data.FilePresetRepository
import com.wallpaperstudio.data.FileScreenOverlayRepository
import com.wallpaperstudio.data.InMemoryProjectRepository
import com.wallpaperstudio.data.PresetRepository
import com.wallpaperstudio.data.ProjectRepository
import com.wallpaperstudio.data.ScreenOverlayRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Minimal manual DI: app-wide singletons shared across screens. */
object AppGraph {
  private lateinit var appContext: Context

  /** The device's own screen; set by [MainActivity] before any UI reads the repositories. */
  var deviceCanvas: CanvasSpec = CanvasSpec()
    private set

  fun init(context: Context, deviceCanvas: CanvasSpec) {
    appContext = context.applicationContext
    this.deviceCanvas = deviceCanvas
  }

  val projectRepository: ProjectRepository by lazy { InMemoryProjectRepository() }

  private val galleryExporter by lazy { GalleryWallpaperExporter(appContext) }

  val exporter: WallpaperExporter
    get() = galleryExporter

  val wallpaperSetter: WallpaperSetter by lazy { SystemWallpaperSetter(appContext, galleryExporter) }

  val exportPreferences: ExportPreferences by lazy {
    ExportPreferences(appContext.getSharedPreferences("export", Context.MODE_PRIVATE))
  }

  /** For work that must outlive a screen, e.g. discarding a closed editor's working copy. */
  val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  val presetRepository: PresetRepository by lazy {
    FilePresetRepository(File(appContext.filesDir, "presets.json"))
  }

  /** The user's own home and lock screen screenshots, for fitting layouts around their apps. */
  val screenOverlayRepository: ScreenOverlayRepository by lazy {
    // Kept out of backups (see res/xml): screenshots are personal and easy to retake.
    FileScreenOverlayRepository(File(appContext.filesDir, "screens"), appContext.contentResolver)
  }
}
