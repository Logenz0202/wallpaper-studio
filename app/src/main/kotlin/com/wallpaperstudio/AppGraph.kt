package com.wallpaperstudio

import android.content.Context
import com.wallpaperstudio.core.model.CanvasSpec
import com.wallpaperstudio.data.FilePresetRepository
import com.wallpaperstudio.data.InMemoryProjectRepository
import com.wallpaperstudio.data.PresetRepository
import com.wallpaperstudio.data.ProjectRepository
import java.io.File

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

  val projectRepository: ProjectRepository by lazy { InMemoryProjectRepository(deviceCanvas) }

  val presetRepository: PresetRepository by lazy {
    FilePresetRepository(File(appContext.filesDir, "presets.json"))
  }
}
