package com.wallpaperstudio

import com.wallpaperstudio.data.InMemoryProjectRepository
import com.wallpaperstudio.data.ProjectRepository

/** Minimal manual DI: app-wide singletons shared across screens. */
object AppGraph {
  val projectRepository: ProjectRepository by lazy { InMemoryProjectRepository() }
}
