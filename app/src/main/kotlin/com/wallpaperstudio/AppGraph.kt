package com.wallpaperstudio

import com.wallpaperstudio.core.model.CanvasSpec
import com.wallpaperstudio.data.InMemoryProjectRepository
import com.wallpaperstudio.data.ProjectRepository

/** Minimal manual DI: app-wide singletons shared across screens. */
object AppGraph {
  /** The device's own screen; set by [MainActivity] before any UI reads the repository. */
  var deviceCanvas: CanvasSpec = CanvasSpec()
    private set

  fun init(deviceCanvas: CanvasSpec) {
    this.deviceCanvas = deviceCanvas
  }

  val projectRepository: ProjectRepository by lazy { InMemoryProjectRepository(deviceCanvas) }
}
