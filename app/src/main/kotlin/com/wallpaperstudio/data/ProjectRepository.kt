package com.wallpaperstudio.data

import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.domain.templates.LayoutTemplates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

interface ProjectRepository {
    val projects: Flow<List<Project>>
    fun getProject(id: String): Flow<Project?>
    suspend fun saveProject(project: Project)
    suspend fun deleteProject(id: String)
}

/**
 * In-memory repository with pre-seeded template projects.
 * Can be swapped with Room or DataStore persistence.
 */
class InMemoryProjectRepository : ProjectRepository {
    private val _projects = MutableStateFlow<Map<String, Project>>(
        listOf(
            LayoutTemplates.createCascadingStaggered(),
            LayoutTemplates.createAsymmetricalHero(),
            LayoutTemplates.createVerticalStrips()
        ).associateBy { it.id }
    )

    override val projects: Flow<List<Project>> = _projects.asStateFlow().map { it.values.toList() }

    override fun getProject(id: String): Flow<Project?> = _projects.asStateFlow().map { it[id] }

    override suspend fun saveProject(project: Project) {
        _projects.value = _projects.value + (project.id to project)
    }

    override suspend fun deleteProject(id: String) {
        _projects.value = _projects.value - id
    }
}
