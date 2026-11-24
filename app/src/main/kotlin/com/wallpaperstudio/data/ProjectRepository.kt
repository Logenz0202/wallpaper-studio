package com.wallpaperstudio.data

import com.wallpaperstudio.core.model.Project
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

interface ProjectRepository {
    val projects: Flow<List<Project>>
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
    private val _projects = MutableStateFlow<Map<String, Project>>(emptyMap())

    override val projects: Flow<List<Project>> = _projects.asStateFlow().map { it.values.toList() }

    override fun getProject(id: String): Flow<Project?> = _projects.asStateFlow().map { it[id] }

    override suspend fun saveProject(project: Project) {
        _projects.value = _projects.value + (project.id to project)
    }

    override suspend fun updateProject(id: String, transform: (Project) -> Project) {
        _projects.update { all -> all[id]?.let { all + (id to transform(it)) } ?: all }
    }

    override suspend fun deleteProject(id: String) {
        _projects.value = _projects.value - id
    }
}
