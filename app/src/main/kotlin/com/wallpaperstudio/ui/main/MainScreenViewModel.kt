package com.wallpaperstudio.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.core.model.CanvasSpec
import com.wallpaperstudio.core.model.GridPreset
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.data.PresetRepository
import com.wallpaperstudio.data.ProjectRepository
import com.wallpaperstudio.domain.templates.LayoutTemplates
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainScreenViewModel(
  private val projectRepository: ProjectRepository,
  private val presetRepository: PresetRepository,
  private val canvas: CanvasSpec,
) : ViewModel() {
  val uiState: StateFlow<MainScreenUiState> =
    combine(projectRepository.projects, presetRepository.presets) { projects, presets ->
        MainScreenUiState.Success(projects, presets.map { PresetPreview(it, previewOf(it)) })
      }
      .catch<MainScreenUiState> { emit(MainScreenUiState.Error(it)) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainScreenUiState.Loading)

  /** Start a new wallpaper from a saved preset; photos are picked fresh. */
  fun createFromPreset(preset: GridPreset, onCreated: (projectId: String) -> Unit) {
    val project = LayoutTemplates.createProject(preset.name, preset.grid, canvas)
    viewModelScope.launch {
      projectRepository.saveProject(project)
      onCreated(project.id)
    }
  }

  fun deletePreset(preset: GridPreset) {
    viewModelScope.launch { presetRepository.delete(preset.id) }
  }

  private fun previewOf(preset: GridPreset) = LayoutTemplates.createProject(preset.name, preset.grid, canvas)
}

/** A preset plus a throwaway photo-less project used only to draw its thumbnail. */
data class PresetPreview(val preset: GridPreset, val preview: Project)

sealed interface MainScreenUiState {
  object Loading : MainScreenUiState

  data class Error(val throwable: Throwable) : MainScreenUiState

  data class Success(val projects: List<Project>, val presets: List<PresetPreview> = emptyList()) :
    MainScreenUiState
}
