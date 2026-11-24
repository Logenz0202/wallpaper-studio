package com.wallpaperstudio.ui.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wallpaperstudio.AppGraph
import com.wallpaperstudio.R
import com.wallpaperstudio.core.model.GridPreset
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.domain.templates.LayoutTemplates
import com.wallpaperstudio.ui.canvas.WallpaperCanvas
import com.wallpaperstudio.ui.theme.WallpaperStudioTheme

@Composable
fun MainScreen(
  onOpenProject: (projectId: String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel {
    MainScreenViewModel(AppGraph.projectRepository, AppGraph.presetRepository, AppGraph.deviceCanvas)
  },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  when (val state = uiState) {
    MainScreenUiState.Loading ->
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(strokeWidth = 2.dp)
      }
    is MainScreenUiState.Success ->
      MainScreen(
        projects = state.projects,
        presets = state.presets,
        onOpenProject = onOpenProject,
        onUsePreset = { preset -> viewModel.createFromPreset(preset, onOpenProject) },
        onDeletePreset = viewModel::deletePreset,
        modifier = modifier,
      )
    is MainScreenUiState.Error ->
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          "Couldn't load projects",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
  }
}

@Composable
internal fun MainScreen(
  projects: List<Project>,
  presets: List<PresetPreview> = emptyList(),
  onOpenProject: (projectId: String) -> Unit = {},
  onUsePreset: (GridPreset) -> Unit = {},
  onDeletePreset: (GridPreset) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val insets = WindowInsets.safeDrawing.asPaddingValues()
  val layoutDirection = LocalLayoutDirection.current
  var pendingDelete by remember { mutableStateOf<GridPreset?>(null) }

  LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    modifier = modifier.fillMaxSize(),
    contentPadding =
      PaddingValues(
        start = insets.calculateStartPadding(layoutDirection) + 20.dp,
        end = insets.calculateEndPadding(layoutDirection) + 20.dp,
        top = insets.calculateTopPadding() + 24.dp,
        bottom = insets.calculateBottomPadding() + 24.dp,
      ),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    fullWidth { Header() }
    items(projects, key = { it.id }) { project ->
      CanvasCard(project = project, label = project.title, onClick = { onOpenProject(project.id) })
    }
    if (presets.isNotEmpty()) {
      fullWidth { SectionTitle("My presets", "Tap to start a new wallpaper · Hold to delete") }
      items(presets, key = { "preset_" + it.preset.id }) { item ->
        CanvasCard(
          project = item.preview,
          label = item.preset.name,
          onClick = { onUsePreset(item.preset) },
          onLongClick = { pendingDelete = item.preset },
        )
      }
    }
  }

  pendingDelete?.let { preset ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      title = { Text("Delete preset?") },
      text = { Text("\"${preset.name}\" will be removed. Wallpapers made from it stay.") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeletePreset(preset)
            pendingDelete = null
          }
        ) {
          Text("Delete")
        }
      },
      dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
    )
  }
}

private fun LazyGridScope.fullWidth(content: @Composable () -> Unit) =
  item(span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun Header() {
  Column(modifier = Modifier.padding(bottom = 4.dp)) {
    Text(
      text = stringResource(R.string.app_name),
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = "Pick a layout to start",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
  Column(modifier = Modifier.padding(top = 12.dp)) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
    Spacer(Modifier.height(2.dp))
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CanvasCard(project: Project, label: String, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
  Column(
    modifier =
      Modifier.clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    WallpaperCanvas(project = project, modifier = Modifier.fillMaxWidth())
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 2.dp, bottom = 2.dp),
    )
  }
}

@Preview(showBackground = true, showSystemUi = true, backgroundColor = 0xFF0E0E10)
@Composable
fun MainScreenPreview() {
  WallpaperStudioTheme { MainScreen(LayoutTemplates.createBuiltIns()) }
}
