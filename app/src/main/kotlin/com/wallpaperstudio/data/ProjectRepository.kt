package com.wallpaperstudio.data

import com.wallpaperstudio.core.model.Project
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

interface ProjectRepository {
  fun getProject(id: String): Flow<Project?>

  suspend fun saveProject(project: Project)

  /** Atomically replace a project with [transform] applied to its latest version. */
  suspend fun updateProject(id: String, transform: (Project) -> Project)

  suspend fun deleteProject(id: String)
}

/**
 * Working copies of wallpapers being edited. Kept in memory only: the app stores layouts, never
 * photos, so a project is discarded once its editor closes.
 */
class InMemoryProjectRepository : ProjectRepository {
  private val projects = MutableStateFlow<Map<String, Project>>(emptyMap())

  override fun getProject(id: String): Flow<Project?> = projects.map { it[id] }

  override suspend fun saveProject(project: Project) {
    projects.update { it + (project.id to project) }
  }

  override suspend fun updateProject(id: String, transform: (Project) -> Project) {
    projects.update { all -> all[id]?.let { all + (id to transform(it)) } ?: all }
  }

  override suspend fun deleteProject(id: String) {
    projects.update { it - id }
  }
}
