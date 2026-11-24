package com.wallpaperstudio.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.PhotoTransform
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.data.PresetRepository
import com.wallpaperstudio.data.ProjectRepository
import com.wallpaperstudio.domain.grid.withGrid
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EditorViewModel(
  private val projectId: String,
  private val repository: ProjectRepository,
  private val presets: PresetRepository,
) : ViewModel() {

  val uiState: StateFlow<EditorUiState> =
    repository
      .getProject(projectId)
      .map { project -> if (project == null) EditorUiState.NotFound else EditorUiState.Ready(project) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EditorUiState.Loading)

  /** Assigns a photo to a frame; replacing a photo resets its transform but never the frame geometry. */
  fun assignPhoto(frameId: String, imageUri: String) =
    update { it.withPhoto(frameId, PhotoTransform(imageUri = imageUri)) }

  fun clearPhoto(frameId: String) = update { it.withoutPhoto(frameId) }

  /** Edit the layout; frames are regenerated and photos stay in cells that still exist. */
  fun updateGrid(transform: (GridSpec) -> GridSpec) = update { it.withGrid(transform(it.grid ?: GridSpec())) }

  /** Save the current layout (never its photos) as a reusable preset. */
  fun saveAsPreset(name: String) {
    viewModelScope.launch {
      val grid = repository.getProject(projectId).first()?.grid ?: return@launch
      presets.save(name, grid)
    }
  }

  private fun update(transform: (Project) -> Project) {
    viewModelScope.launch { repository.updateProject(projectId, transform) }
  }
}

sealed interface EditorUiState {
  data object Loading : EditorUiState

  data object NotFound : EditorUiState

  data class Ready(val project: Project) : EditorUiState
}
