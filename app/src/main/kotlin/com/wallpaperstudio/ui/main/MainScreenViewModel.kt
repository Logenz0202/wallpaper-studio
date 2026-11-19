package com.wallpaperstudio.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.data.ProjectRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class MainScreenViewModel(projectRepository: ProjectRepository) : ViewModel() {
  val uiState: StateFlow<MainScreenUiState> =
    projectRepository.projects
      .map<List<Project>, MainScreenUiState> { projects ->
        MainScreenUiState.Success(projects.sortedBy { it.createdAt })
      }
      .catch { emit(MainScreenUiState.Error(it)) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainScreenUiState.Loading)
}

sealed interface MainScreenUiState {
  object Loading : MainScreenUiState

  data class Error(val throwable: Throwable) : MainScreenUiState

  data class Success(val projects: List<Project>) : MainScreenUiState
}
