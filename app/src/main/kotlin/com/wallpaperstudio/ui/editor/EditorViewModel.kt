package com.wallpaperstudio.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.core.model.PhotoTransform
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.data.ProjectRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EditorViewModel(
  private val projectId: String,
  private val repository: ProjectRepository,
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

  private fun update(transform: (Project) -> Project) {
    viewModelScope.launch {
      val current = repository.getProject(projectId).first() ?: return@launch
      repository.saveProject(transform(current))
    }
  }
}

sealed interface EditorUiState {
  data object Loading : EditorUiState

  data object NotFound : EditorUiState

  data class Ready(val project: Project) : EditorUiState
}
