package com.wallpaperstudio.ui.editor

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wallpaperstudio.AppGraph
import com.wallpaperstudio.core.media.rememberFramePhotoPicker
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.ui.canvas.WallpaperCanvas
import com.wallpaperstudio.ui.theme.AppIcons

private enum class EditorMode(val label: String) {
  PHOTOS("Photos"),
  LAYOUT("Layout"),
}

@Composable
fun EditorScreen(
  projectId: String,
  onBack: () -> Unit,
  viewModel: EditorViewModel =
    viewModel(key = projectId) {
      EditorViewModel(projectId, AppGraph.projectRepository, AppGraph.presetRepository)
    },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val picker =
    rememberFramePhotoPicker { frameId, uri -> viewModel.assignPhoto(frameId, uri.toString()) }

  when (val state = uiState) {
    EditorUiState.Loading ->
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(strokeWidth = 2.dp)
      }
    EditorUiState.NotFound ->
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Project not found", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    is EditorUiState.Ready ->
      EditorContent(
        project = state.project,
        onBack = onBack,
        onPickPhoto = { frameId -> picker.pickPhotoForFrame(frameId) },
        onRemovePhoto = { frameId -> viewModel.clearPhoto(frameId) },
        onGridChange = viewModel::updateGrid,
        onSavePreset = { name ->
          viewModel.saveAsPreset(name)
          Toast.makeText(context, "Preset \"$name\" saved", Toast.LENGTH_SHORT).show()
        },
      )
  }
}

@Composable
private fun EditorContent(
  project: Project,
  onBack: () -> Unit,
  onPickPhoto: (frameId: String) -> Unit,
  onRemovePhoto: (frameId: String) -> Unit,
  onGridChange: ((GridSpec) -> GridSpec) -> Unit,
  onSavePreset: (name: String) -> Unit,
) {
  var mode by rememberSaveable { mutableStateOf(EditorMode.PHOTOS) }
  var rawSelection by remember { mutableStateOf(emptySet<String>()) }
  var showSaveDialog by remember { mutableStateOf(false) }
  val grid = project.grid
  // Layout edits regenerate frames; keep only selected frames that still exist.
  val frameIds = project.frames.mapTo(HashSet()) { it.id }
  val selection = rawSelection.filterTo(HashSet()) { it in frameIds }

  Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(AppIcons.Back, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
      }
      Text(
        text = project.title,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      if (grid != null) {
        ModeSwitch(mode) {
          mode = it
          rawSelection = emptySet()
        }
      }
    }

    Box(
      modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      val editingLayout = mode == EditorMode.LAYOUT
      WallpaperCanvas(
        project = project,
        interactive = true,
        showAddHints = !editingLayout,
        selectedFrameIds = if (editingLayout) selection else emptySet(),
        onFrameClick = { frame ->
          if (editingLayout) {
            rawSelection = if (frame.id in selection) selection - frame.id else selection + frame.id
          } else {
            onPickPhoto(frame.id)
          }
        },
        onFrameLongClick = { frame -> if (!editingLayout) onRemovePhoto(frame.id) },
      )
    }

    if (mode == EditorMode.LAYOUT && grid != null) {
      LayoutPanel(
        grid = grid,
        selection = selection,
        onGridChange = onGridChange,
        onClearSelection = { rawSelection = emptySet() },
        onSavePreset = { showSaveDialog = true },
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
      )
    } else {
      Text(
        text = if (project.photos.isEmpty()) "Tap a frame to add a photo" else "Tap to replace · Hold to remove",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier =
          Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 4.dp, bottom = 16.dp),
      )
    }
  }

  if (showSaveDialog) {
    SavePresetDialog(
      initialName = project.title,
      onDismiss = { showSaveDialog = false },
      onSave = { name ->
        showSaveDialog = false
        onSavePreset(name)
      },
    )
  }
}

@Composable
private fun ModeSwitch(mode: EditorMode, onChange: (EditorMode) -> Unit) {
  SingleChoiceSegmentedButtonRow {
    EditorMode.entries.forEachIndexed { i, m ->
      SegmentedButton(
        selected = m == mode,
        onClick = { onChange(m) },
        shape = SegmentedButtonDefaults.itemShape(i, EditorMode.entries.size),
        icon = {},
        colors =
          SegmentedButtonDefaults.colors(
            activeContainerColor = MaterialTheme.colorScheme.primary,
            activeContentColor = MaterialTheme.colorScheme.onPrimary,
            inactiveContainerColor = MaterialTheme.colorScheme.background,
            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
      ) {
        Text(m.label, style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun SavePresetDialog(initialName: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
  var name by rememberSaveable { mutableStateOf(initialName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    title = { Text("Save as preset") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          "Saves the layout only. Photos are picked fresh each time.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Name") })
      }
    },
    confirmButton = {
      TextButton(onClick = { onSave(name.trim()) }, enabled = name.isNotBlank()) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
