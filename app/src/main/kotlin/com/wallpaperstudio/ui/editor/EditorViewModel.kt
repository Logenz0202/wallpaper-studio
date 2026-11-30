package com.wallpaperstudio.ui.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wallpaperstudio.core.export.ExportOptions
import com.wallpaperstudio.core.export.WallpaperExporter
import com.wallpaperstudio.core.export.WallpaperSetter
import com.wallpaperstudio.core.export.WallpaperTarget
import com.wallpaperstudio.core.model.GridPreset
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.PhotoTransform
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.data.PresetRepository
import com.wallpaperstudio.data.ProjectRepository
import com.wallpaperstudio.domain.grid.withGrid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EditorViewModel(
  private val projectId: String,
  private val repository: ProjectRepository,
  private val presets: PresetRepository,
  private val exporter: WallpaperExporter,
  /** Outlives this ViewModel: saves must finish even if the editor closes right after. */
  private val appScope: CoroutineScope,
  private val wallpaperSetter: WallpaperSetter,
) : ViewModel() {

  val uiState: StateFlow<EditorUiState> =
    combine(repository.getProject(projectId), presets.presets) { project, saved ->
        if (project == null) EditorUiState.NotFound
        else EditorUiState.Ready(project, saved.firstOrNull { it.id == project.sourcePresetId })
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EditorUiState.Loading)

  /** The layout as last saved (or as opened), to tell whether there are unsaved layout changes. */
  private val savedGrid = MutableStateFlow<GridSpec?>(null)

  init {
    viewModelScope.launch { savedGrid.value = repository.getProject(projectId).first()?.grid }
  }

  /** True when the layout differs from how it was opened or last saved. Photos don't count. */
  val hasUnsavedLayoutChanges: StateFlow<Boolean> =
    combine(repository.getProject(projectId), savedGrid) { project, saved ->
        val grid = project?.grid
        grid != null && saved != null && grid != saved
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, false)

  private val _export = MutableStateFlow<ExportState>(ExportState.Idle)
  val exportState: StateFlow<ExportState> = _export.asStateFlow()

  /** Assigns a photo to a frame; replacing a photo resets its transform but never the frame geometry. */
  fun assignPhoto(frameId: String, imageUri: String) =
    update { it.withPhoto(frameId, PhotoTransform(imageUri = imageUri)) }

  fun clearPhoto(frameId: String) = update { it.withoutPhoto(frameId) }

  /** Change which part of the photo shows in its cell (zoom/pan). */
  fun setPhotoFraming(frameId: String, framing: PhotoTransform) = update { p ->
    val photo = p.photoForFrame(frameId) ?: return@update p
    p.withPhoto(frameId, framing.copy(imageUri = photo.imageUri))
  }

  /** Back to the whole cell covered by the centre of the photo. */
  fun resetPhotoFraming(frameId: String) = update { p ->
    val photo = p.photoForFrame(frameId) ?: return@update p
    p.withPhoto(frameId, PhotoTransform(imageUri = photo.imageUri))
  }

  /** Edit the layout; frames are regenerated and photos stay in cells that still exist. */
  fun updateGrid(transform: (GridSpec) -> GridSpec) = update { it.withGrid(transform(it.grid ?: GridSpec())) }

  /** Save the current layout (never its photos) as a new custom layout, and keep editing against it. */
  fun saveAsNewLayout(name: String) {
    appScope.launch {
      val project = repository.getProject(projectId).first() ?: return@launch
      val grid = project.grid ?: return@launch
      val preset = presets.save(name, grid)
      savedGrid.value = grid
      repository.updateProject(projectId) { it.copy(title = preset.name, sourcePresetId = preset.id) }
    }
  }

  /** Overwrite the custom layout this project was opened from. */
  fun updateSourceLayout() {
    appScope.launch {
      val project = repository.getProject(projectId).first() ?: return@launch
      val id = project.sourcePresetId ?: return@launch
      val grid = project.grid ?: return@launch
      presets.update(id, grid)
      savedGrid.value = grid
    }
  }

  /** Render at full screen resolution with the export sheet's [options] and save to the photo gallery. */
  fun export(options: ExportOptions) {
    if (_export.value is ExportState.Working) return
    _export.value = ExportState.Working
    viewModelScope.launch {
      _export.value =
        try {
          val project = repository.getProject(projectId).first() ?: error("Project not found")
          ExportState.Done(exporter.export(project, options))
        } catch (e: Exception) {
          ExportState.Failed(e.message ?: "Export failed")
        }
    }
  }

  /** Render with the export sheet's [options] and apply it as the wallpaper of [target]. */
  fun setWallpaper(options: ExportOptions, target: WallpaperTarget) {
    if (_export.value is ExportState.Working) return
    _export.value = ExportState.Working
    viewModelScope.launch {
      _export.value =
        try {
          val project = repository.getProject(projectId).first() ?: error("Project not found")
          wallpaperSetter.set(project, options, target)
          ExportState.Applied(target)
        } catch (e: Exception) {
          ExportState.Failed(e.message ?: "Couldn't set the wallpaper")
        }
    }
  }

  fun dismissExportResult() {
    if (_export.value !is ExportState.Working) _export.value = ExportState.Idle
  }

  private fun update(transform: (Project) -> Project) {
    viewModelScope.launch { repository.updateProject(projectId, transform) }
  }

  override fun onCleared() {
    // The app keeps layouts, not wallpapers: drop the working copy (and its photo references).
    appScope.launch { repository.deleteProject(projectId) }
  }
}

sealed interface EditorUiState {
  data object Loading : EditorUiState

  data object NotFound : EditorUiState

  /** [source] is the custom layout this project was opened from, if any. */
  data class Ready(val project: Project, val source: GridPreset? = null) : EditorUiState
}

sealed interface ExportState {
  data object Idle : ExportState

  data object Working : ExportState

  data class Done(val uri: Uri) : ExportState

  /** Set as the phone's wallpaper on [target]. */
  data class Applied(val target: WallpaperTarget) : ExportState

  data class Failed(val message: String) : ExportState
}
