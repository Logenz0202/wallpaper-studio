package com.wallpaperstudio.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.core.model.CanvasSpec
import com.wallpaperstudio.core.model.GridPreset
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.data.PresetRepository
import com.wallpaperstudio.data.ProjectRepository
import com.wallpaperstudio.domain.templates.LayoutTemplates
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainScreenViewModel(
  private val projectRepository: ProjectRepository,
  private val presetRepository: PresetRepository,
  private val canvas: CanvasSpec,
) : ViewModel() {

  /** Built-in layouts: fixed starting points, never modified. */
  val builtIns: List<LayoutPreview> =
    LayoutTemplates.builtIns.map { (name, grid) ->
      LayoutPreview(name, grid, LayoutTemplates.createProject(name, grid, canvas))
    }

  val uiState: StateFlow<MainScreenUiState> =
    presetRepository.presets
      .map<List<GridPreset>, MainScreenUiState> { saved ->
        MainScreenUiState.Success(
          saved.map { LayoutPreview(it.name, it.grid, LayoutTemplates.createProject(it.name, it.grid, canvas), it) }
        )
      }
      .catch { emit(MainScreenUiState.Error(it)) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainScreenUiState.Loading)

  /** Open a fresh working copy of a layout; photos are picked anew every time. */
  fun open(layout: LayoutPreview, onOpened: (projectId: String) -> Unit) {
    val project =
      LayoutTemplates.createProject(layout.name, layout.grid, canvas).copy(sourcePresetId = layout.custom?.id)
    viewModelScope.launch {
      projectRepository.saveProject(project)
      onOpened(project.id)
    }
  }

  fun delete(custom: GridPreset) {
    viewModelScope.launch { presetRepository.delete(custom.id) }
  }
}

/** A layout plus a photo-less project used only to draw its thumbnail. [custom] is set for user layouts. */
data class LayoutPreview(
  val name: String,
  val grid: GridSpec,
  val preview: Project,
  val custom: GridPreset? = null,
)

sealed interface MainScreenUiState {
  object Loading : MainScreenUiState

  data class Error(val throwable: Throwable) : MainScreenUiState

  data class Success(val customLayouts: List<LayoutPreview>) : MainScreenUiState
}
