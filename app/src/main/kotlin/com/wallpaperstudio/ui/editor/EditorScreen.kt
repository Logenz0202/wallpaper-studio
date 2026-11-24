package com.wallpaperstudio.ui.editor

import androidx.activity.compose.BackHandler
import com.wallpaperstudio.core.model.GridPreset
import androidx.core.content.ContextCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.size
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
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
import com.wallpaperstudio.core.model.OffsetPattern
import com.wallpaperstudio.domain.grid.GridLayout
import com.wallpaperstudio.core.model.PhotoTransform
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
      EditorViewModel(
        projectId,
        AppGraph.projectRepository,
        AppGraph.presetRepository,
        AppGraph.exporter,
        AppGraph.appScope,
      )
    },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val exportState by viewModel.exportState.collectAsStateWithLifecycle()
  val unsavedLayout by viewModel.hasUnsavedLayoutChanges.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val picker =
    rememberFramePhotoPicker { frameId, uri -> viewModel.assignPhoto(frameId, uri.toString()) }

  // Android 9 and older need storage permission to write to Pictures.
  val storagePermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) viewModel.export()
      else Toast.makeText(context, "Storage permission is needed to save the wallpaper", Toast.LENGTH_LONG).show()
    }
  val startExport = {
    val legacy = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
    val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
    if (legacy && ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
      storagePermission.launch(permission)
    } else {
      viewModel.export()
    }
  }
  LaunchedEffect(exportState) {
    when (val s = exportState) {
      is ExportState.Done -> {
        Toast.makeText(context, "Saved to Pictures/Wallpaper Studio", Toast.LENGTH_SHORT).show()
        viewModel.dismissExportResult()
      }
      is ExportState.Failed -> {
        Toast.makeText(context, "Export failed: ${s.message}", Toast.LENGTH_LONG).show()
        viewModel.dismissExportResult()
      }
      else -> Unit
    }
  }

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
        source = state.source,
        exporting = exportState is ExportState.Working,
        unsavedLayout = unsavedLayout,
        onBack = onBack,
        onPickPhoto = { frameId -> picker.pickPhotoForFrame(frameId) },
        onRemovePhoto = { frameId -> viewModel.clearPhoto(frameId) },
        onAdjustPhoto = viewModel::setPhotoFraming,
        onResetPhoto = viewModel::resetPhotoFraming,
        onGridChange = viewModel::updateGrid,
        onExport = startExport,
        onSaveNew = { name ->
          viewModel.saveAsNewLayout(name)
          Toast.makeText(context, "Saved \"$name\" to custom layouts", Toast.LENGTH_SHORT).show()
        },
        onUpdateSource = {
          viewModel.updateSourceLayout()
          Toast.makeText(context, "Layout updated", Toast.LENGTH_SHORT).show()
        },
      )
  }
}

@Composable
private fun EditorContent(
  project: Project,
  source: GridPreset?,
  exporting: Boolean,
  unsavedLayout: Boolean,
  onBack: () -> Unit,
  onPickPhoto: (frameId: String) -> Unit,
  onRemovePhoto: (frameId: String) -> Unit,
  onAdjustPhoto: (frameId: String, PhotoTransform) -> Unit,
  onResetPhoto: (frameId: String) -> Unit,
  onGridChange: ((GridSpec) -> GridSpec) -> Unit,
  onExport: () -> Unit,
  onSaveNew: (name: String) -> Unit,
  onUpdateSource: () -> Unit,
) {
  var mode by rememberSaveable { mutableStateOf(EditorMode.PHOTOS) }
  var tab by rememberSaveable { mutableStateOf(LayoutTab.GRID) }
  // Join selects single cells; Shift (manual) selects whole columns/rows. Both reset on tab change.
  var rawSelection by remember { mutableStateOf(emptySet<String>()) }
  var shiftLines by remember { mutableStateOf(emptySet<Int>()) }
  var showSaveDialog by remember { mutableStateOf(false) }
  var leaveAfterSave by remember { mutableStateOf(false) }
  var confirmLeave by remember { mutableStateOf(false) }
  // Both the back arrow and the system back gesture ask first if the layout has unsaved changes.
  val requestBack = { if (unsavedLayout) confirmLeave = true else onBack() }
  BackHandler(enabled = unsavedLayout) { confirmLeave = true }
  var confirmEmptyExport by remember { mutableStateOf(false) }
  val emptyFrames = project.frames.count { project.photoForFrame(it.id) == null }
  val grid = project.grid
  // Layout edits regenerate frames; keep only selected frames that still exist.
  val frameIds = project.frames.mapTo(HashSet()) { it.id }
  val selection = rawSelection.filterTo(HashSet()) { it in frameIds }
  val lineCount = grid?.let { GridLayout.lineCount(it) } ?: 0
  val selectedLines = shiftLines.filterTo(HashSet()) { it < lineCount }
  val manualShift =
    grid != null && GridLayout.canOffset(grid) && grid.offsetPattern == OffsetPattern.CUSTOM
  val clearSelection = {
    rawSelection = emptySet()
    shiftLines = emptySet()
  }

  Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = requestBack) {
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
          clearSelection()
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
        selectedFrameIds =
          when {
            !editingLayout || grid == null -> emptySet()
            tab == LayoutTab.JOIN -> selection
            tab == LayoutTab.SHIFT && manualShift -> GridLayout.framesInLines(grid, frameIds, selectedLines)
            else -> emptySet()
          },
        onFrameClick = { frame ->
          when {
            !editingLayout -> onPickPhoto(frame.id)
            grid == null -> Unit
            tab == LayoutTab.JOIN ->
              rawSelection = if (frame.id in selection) selection - frame.id else selection + frame.id
            tab == LayoutTab.SHIFT && manualShift -> {
              val lines = GridLayout.linesOf(grid, frame.id)?.toSet().orEmpty()
              shiftLines = if (selectedLines.containsAll(lines)) selectedLines - lines else selectedLines + lines
            }
          }
        },
        onFrameLongClick = { frame -> if (!editingLayout) onRemovePhoto(frame.id) },
        onPhotoAdjust = if (editingLayout) null else { frame, t -> onAdjustPhoto(frame.id, t) },
        onFrameDoubleClick =
          if (editingLayout) null else { frame -> if (project.photoForFrame(frame.id) != null) onResetPhoto(frame.id) },
      )
    }

    if (mode == EditorMode.LAYOUT && grid != null) {
      LayoutPanel(
        grid = grid,
        canvasWidthPx = project.canvasSpec.width,
        tab = tab,
        onTabChange = {
          tab = it
          clearSelection()
        },
        joinSelection = selection,
        shiftLines = if (manualShift) selectedLines else emptySet(),
        onGridChange = onGridChange,
        onClearSelection = clearSelection,
        onSave = { showSaveDialog = true },
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
      )
    } else {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (project.photos.isEmpty()) "Tap a frame to add a photo"
            else "Drag or pinch to frame · Tap to replace · Hold to remove",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        Button(
          onClick = { if (emptyFrames > 0) confirmEmptyExport = true else onExport() },
          enabled = project.photos.isNotEmpty() && !exporting,
        ) {
          if (exporting) {
            CircularProgressIndicator(
              strokeWidth = 2.dp,
              modifier = Modifier.size(16.dp),
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text("Exporting")
          } else {
            Text("Export")
          }
        }
      }
    }
  }

  if (showSaveDialog) {
    SaveLayoutDialog(
      initialName = project.title,
      source = source,
      onDismiss = {
        showSaveDialog = false
        leaveAfterSave = false
      },
      onSaveNew = { name ->
        showSaveDialog = false
        onSaveNew(name)
        if (leaveAfterSave) onBack()
      },
      onUpdate = {
        showSaveDialog = false
        onUpdateSource()
        if (leaveAfterSave) onBack()
      },
    )
  }

  if (confirmLeave) {
    AlertDialog(
      onDismissRequest = { confirmLeave = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      title = { Text("Save layout changes?") },
      text = {
        Text(
          if (source != null) "You changed \"${source.name}\". Save the changes, or quit and lose them."
          else "Save this layout to your custom layouts, or quit and lose the changes."
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            confirmLeave = false
            leaveAfterSave = true
            showSaveDialog = true
          }
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        Row {
          TextButton(onClick = { confirmLeave = false }) { Text("Cancel") }
          TextButton(
            onClick = {
              confirmLeave = false
              onBack()
            }
          ) {
            Text("Quit")
          }
        }
      },
    )
  }

  if (confirmEmptyExport) {
    AlertDialog(
      onDismissRequest = { confirmEmptyExport = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      title = { Text(if (emptyFrames == 1) "1 frame is empty" else "$emptyFrames frames are empty") },
      text = { Text("Empty frames are left out and show the background. Export anyway?") },
      confirmButton = {
        TextButton(
          onClick = {
            confirmEmptyExport = false
            onExport()
          }
        ) {
          Text("Export")
        }
      },
      dismissButton = { TextButton(onClick = { confirmEmptyExport = false }) { Text("Cancel") } },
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
private fun SaveLayoutDialog(
  initialName: String,
  source: GridPreset?,
  onDismiss: () -> Unit,
  onSaveNew: (String) -> Unit,
  onUpdate: () -> Unit,
) {
  var name by rememberSaveable { mutableStateOf(if (source != null) "${source.name} copy" else initialName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    title = { Text("Save layout") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          "Saves the layout only. Photos are picked fresh each time.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (source != null) {
          OutlinedButton(onClick = onUpdate, modifier = Modifier.fillMaxWidth()) {
            Text("Update \"${source.name}\"", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          Text(
            "or save as a new layout:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Name") })
      }
    },
    confirmButton = {
      TextButton(onClick = { onSaveNew(name.trim()) }, enabled = name.isNotBlank()) {
        Text(if (source != null) "Save new" else "Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
