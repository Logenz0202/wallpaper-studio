package com.wallpaperstudio.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wallpaperstudio.AppGraph
import com.wallpaperstudio.core.media.rememberFramePhotoPicker
import com.wallpaperstudio.core.model.GridPreset
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.OffsetPattern
import com.wallpaperstudio.core.model.PhoneScreen
import com.wallpaperstudio.core.model.PhotoTransform
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.data.ScreenOverlay
import com.wallpaperstudio.core.export.ExportOptions
import com.wallpaperstudio.core.export.WallpaperTarget
import com.wallpaperstudio.data.ExportPreferences
import com.wallpaperstudio.data.ScreenImportResult
import com.wallpaperstudio.data.ScreenOverlayRepository
import com.wallpaperstudio.domain.grid.GridLayout
import com.wallpaperstudio.ui.canvas.WallpaperCanvas
import com.wallpaperstudio.ui.preview.PhoneScreenOverlay
import com.wallpaperstudio.ui.theme.AppIcons
import com.wallpaperstudio.ui.theme.ButtonBorderWidth
import com.wallpaperstudio.ui.theme.filledButtonBorder
import kotlinx.coroutines.launch

private enum class EditorMode(val label: String) {
  PHOTOS("Photos"),
  LAYOUT("Edit"),
}

/** The phone UI is drawn slightly see-through so the frames and photos under it stay visible. */
private const val OVERLAY_ALPHA = 0.85f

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
        AppGraph.wallpaperSetter,
      )
    },
  screenOverlays: ScreenOverlayRepository = AppGraph.screenOverlayRepository,
  exportPreferences: ExportPreferences = AppGraph.exportPreferences,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val overlays by screenOverlays.overlays.collectAsStateWithLifecycle()
  val scope = rememberCoroutineScope()
  val exportState by viewModel.exportState.collectAsStateWithLifecycle()
  val unsavedLayout by viewModel.hasUnsavedLayoutChanges.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val picker =
    rememberFramePhotoPicker { frameId, uri -> viewModel.assignPhoto(frameId, uri.toString()) }

  // Android 9 and older need storage permission to write to Pictures. The chosen background waits
  // here while the permission dialog is up (those versions have no home-screen zoom to undo).
  var pendingBackground by rememberSaveable { mutableLongStateOf(BackgroundSwatches.first().argb) }
  val storagePermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) viewModel.export(ExportOptions(background = pendingBackground))
      else Toast.makeText(context, "Storage permission is needed to save the wallpaper", Toast.LENGTH_LONG).show()
    }
  val startExport = { options: ExportOptions ->
    val legacy = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
    val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
    if (legacy && ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
      pendingBackground = options.background
      storagePermission.launch(permission)
    } else {
      viewModel.export(options)
    }
  }
  LaunchedEffect(exportState) {
    when (val s = exportState) {
      is ExportState.Done -> {
        Toast.makeText(context, "Saved to Pictures/Wallpaper Studio", Toast.LENGTH_SHORT).show()
        viewModel.dismissExportResult()
      }
      is ExportState.Applied -> {
        val where =
          when (s.target) {
            WallpaperTarget.HOME -> "home screen"
            WallpaperTarget.LOCK -> "lock screen"
            WallpaperTarget.BOTH -> "home and lock screens"
          }
        Toast.makeText(context, "Wallpaper set on your $where", Toast.LENGTH_SHORT).show()
        viewModel.dismissExportResult()
      }
      is ExportState.Failed -> {
        Toast.makeText(context, "Failed: ${s.message}", Toast.LENGTH_LONG).show()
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
        onSetWallpaper = viewModel::setWallpaper,
        onSaveNew = { name ->
          viewModel.saveAsNewLayout(name)
          Toast.makeText(context, "Saved \"$name\" to custom layouts", Toast.LENGTH_SHORT).show()
        },
        onUpdateSource = {
          viewModel.updateSourceLayout()
          Toast.makeText(context, "Layout updated", Toast.LENGTH_SHORT).show()
        },
        overlays = overlays,
        onImportScreen = screenOverlays::import,
        onRemoveScreens = { scope.launch { PhoneScreen.entries.forEach { screenOverlays.remove(it) } } },
        exportPreferences = exportPreferences,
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
  onExport: (ExportOptions) -> Unit,
  onSetWallpaper: (ExportOptions, WallpaperTarget) -> Unit,
  onSaveNew: (name: String) -> Unit,
  onUpdateSource: () -> Unit,
  overlays: Map<PhoneScreen, ScreenOverlay>,
  onImportScreen: suspend (PhoneScreen, Uri, evenIfNotBlack: Boolean) -> ScreenImportResult,
  onRemoveScreens: () -> Unit,
  exportPreferences: ExportPreferences,
) {
  var mode by rememberSaveable { mutableStateOf(EditorMode.PHOTOS) }
  var tab by rememberSaveable { mutableStateOf(LayoutTab.GRID) }
  // The phone UI drawn over the canvas while editing, so the layout can be fitted around it.
  var overlayScreen by rememberSaveable { mutableStateOf<PhoneScreen?>(null) }
  // Join selects single cells; Shift (manual) selects whole columns/rows. Both reset on tab change.
  var rawSelection by remember { mutableStateOf(emptySet<String>()) }
  var shiftLines by remember { mutableStateOf(emptySet<Int>()) }
  var showSaveDialog by remember { mutableStateOf(false) }
  var confirmLeave by remember { mutableStateOf(false) }
  // Both the back arrow and the system back gesture ask first if the layout has unsaved changes.
  val requestBack = { if (unsavedLayout) confirmLeave = true else onBack() }
  BackHandler(enabled = unsavedLayout) { confirmLeave = true }
  // Saving or setting the wallpaper with empty frames asks first; this is what runs on "Continue".
  var afterEmptyFramesConfirmed by remember { mutableStateOf<(() -> Unit)?>(null) }
  // Background is picked in the export sheet, the last step; the editor itself stays black.
  var showExportSheet by rememberSaveable { mutableStateOf(false) }
  var exportBackground by rememberSaveable { mutableLongStateOf(BackgroundSwatches.first().argb) }
  var matchHomeZoom by remember { mutableStateOf(exportPreferences.matchHomeZoom) }
  val homeZoom = project.canvasSpec.homeZoom
  val exportOptions = ExportOptions(background = exportBackground, homeZoom = if (matchHomeZoom) homeZoom else 1f)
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
        Icon(AppIcons.Back, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
      }
      Text(
        text = project.title,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      PhoneOverlayButton(
        shown = overlayScreen,
        mine = overlays.keys,
        onShow = { overlayScreen = it },
        onImport = onImportScreen,
        onRemoveMine = onRemoveScreens,
      )
      Spacer(Modifier.width(8.dp))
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
        // Touches pass straight through the overlay to the frames beneath it.
        overlay =
          overlayScreen?.let { screen ->
            { PhoneScreenOverlay(screen, overlays[screen], Modifier.alpha(OVERLAY_ALPHA)) }
          },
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text =
            if (project.photos.isEmpty()) "Tap a frame to add a photo"
            else "Drag or pinch to frame · Tap to replace · Hold to remove",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        ExportButton(
          exporting = exporting,
          enabled = project.photos.isNotEmpty(),
          onClick = { showExportSheet = true },
        )
      }
    }
  }

  if (showSaveDialog) {
    SaveLayoutDialog(
      initialName = project.title,
      source = source,
      onDismiss = { showSaveDialog = false },
      // Saving finishes the layout: go back to the main screen, where it now appears.
      onSaveNew = { name ->
        showSaveDialog = false
        onSaveNew(name)
        onBack()
      },
      onUpdate = {
        showSaveDialog = false
        onUpdateSource()
        onBack()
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

  if (showExportSheet) {
    ExportSheet(
      project = project,
      background = exportBackground,
      onBackgroundChange = { exportBackground = it },
      homeZoom = homeZoom,
      matchHomeZoom = matchHomeZoom,
      onMatchHomeZoomChange = {
        matchHomeZoom = it
        exportPreferences.matchHomeZoom = it
      },
      onSave = {
        showExportSheet = false
        val save = { onExport(exportOptions) }
        if (emptyFrames > 0) afterEmptyFramesConfirmed = save else save()
      },
      onSetWallpaper = { target ->
        showExportSheet = false
        val apply = { onSetWallpaper(exportOptions, target) }
        if (emptyFrames > 0) afterEmptyFramesConfirmed = apply else apply()
      },
      onDismiss = { showExportSheet = false },
    )
  }

  afterEmptyFramesConfirmed?.let { proceed ->
    AlertDialog(
      onDismissRequest = { afterEmptyFramesConfirmed = null },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      title = { Text(if (emptyFrames == 1) "1 frame is empty" else "$emptyFrames frames are empty") },
      text = { Text("Empty frames are left out and show the background. Continue anyway?") },
      confirmButton = {
        TextButton(
          onClick = {
            afterEmptyFramesConfirmed = null
            proceed()
          }
        ) {
          Text("Continue")
        }
      },
      dismissButton = { TextButton(onClick = { afterEmptyFramesConfirmed = null }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun ModeSwitch(mode: EditorMode, onChange: (EditorMode) -> Unit) =
  PillSwitch(EditorMode.entries, mode, { it.label }, onChange)

/**
 * A compact switch: options sit in one outlined pill, each only as wide as its label, and the
 * chosen one is filled with the accent (with a border in its text colour, like other coloured
 * buttons). Material's segmented row makes every option as wide as the widest, which crowded the
 * header once there were three.
 */
@Composable
private fun <T> PillSwitch(options: List<T>, selected: T, label: (T) -> String, onChange: (T) -> Unit) {
  val pill = RoundedCornerShape(50)
  Row(
    modifier =
      Modifier.selectableGroup()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, pill)
        .padding(3.dp),
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    options.forEach { option ->
      val isSelected = option == selected
      Box(
        modifier =
          Modifier.clip(pill)
            .then(
              if (isSelected) {
                Modifier.background(MaterialTheme.colorScheme.primary, pill)
                  .border(ButtonBorderWidth, MaterialTheme.colorScheme.onPrimary, pill)
              } else Modifier
            )
            .selectable(selected = isSelected, role = Role.Tab, onClick = { onChange(option) })
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          label(option),
          style = MaterialTheme.typography.labelLarge,
          color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun ExportButton(exporting: Boolean, enabled: Boolean, onClick: () -> Unit) {
  val active = enabled && !exporting
  Button(onClick = onClick, enabled = active, border = filledButtonBorder(active)) {
    if (exporting) {
      CircularProgressIndicator(
        strokeWidth = 2.dp,
        modifier = Modifier.size(16.dp),
        color = MaterialTheme.colorScheme.onPrimary,
      )
      Spacer(Modifier.width(8.dp))
      Text("Working")
    } else {
      Text("Export")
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
