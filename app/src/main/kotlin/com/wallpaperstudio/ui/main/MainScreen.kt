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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wallpaperstudio.AppGraph
import com.wallpaperstudio.R
import com.wallpaperstudio.core.model.GridPreset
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
    // Built-ins need nothing loaded, so show them straight away while custom layouts load.
    MainScreenUiState.Loading ->
      MainScreen(
        builtIns = viewModel.builtIns,
        customLayouts = emptyList(),
        customLoaded = false,
        onOpen = { layout -> viewModel.open(layout, onOpenProject) },
        modifier = modifier,
      )
    is MainScreenUiState.Success ->
      MainScreen(
        builtIns = viewModel.builtIns,
        customLayouts = state.customLayouts,
        onOpen = { layout -> viewModel.open(layout, onOpenProject) },
        onDelete = viewModel::delete,
        modifier = modifier,
      )
    is MainScreenUiState.Error ->
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          "Couldn't load layouts",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
  }
}

@Composable
internal fun MainScreen(
  builtIns: List<LayoutPreview>,
  customLayouts: List<LayoutPreview>,
  customLoaded: Boolean = true,
  onOpen: (LayoutPreview) -> Unit = {},
  onDelete: (GridPreset) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val insets = WindowInsets.safeDrawing.asPaddingValues()
  val layoutDirection = LocalLayoutDirection.current
  val start = insets.calculateStartPadding(layoutDirection) + 20.dp
  val end = insets.calculateEndPadding(layoutDirection) + 20.dp
  var pendingDelete by remember { mutableStateOf<GridPreset?>(null) }

  LazyVerticalGrid(
    columns = GridCells.Fixed(3),
    modifier = modifier.fillMaxSize(),
    contentPadding =
      PaddingValues(
        start = start,
        end = end,
        top = insets.calculateTopPadding() + 24.dp,
        bottom = insets.calculateBottomPadding() + 24.dp,
      ),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    fullWidth { Header() }

    // Built-in layouts: one horizontally scrolling row of small icons, edge to edge.
    fullWidth {
      LazyRow(
        modifier = Modifier.bleed(start, end),
        contentPadding = PaddingValues(start = start, end = end),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        items(builtIns, key = { it.name }) { layout ->
          LayoutTile(layout, width = 64.dp, onClick = { onOpen(layout) })
        }
      }
    }

    fullWidth {
      SectionTitle(
        "Custom layouts",
        if (customLayouts.isEmpty()) null else "Tap to use · Hold to delete",
      )
    }
    if (customLayouts.isEmpty()) {
      if (customLoaded) fullWidth {
        Text(
          "Open any layout, change it in Layout mode and tap Save layout. Your layouts will appear here.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(customLayouts, key = { it.custom!!.id }) { layout ->
        LayoutTile(
          layout,
          width = null,
          onClick = { onOpen(layout) },
          onLongClick = { pendingDelete = layout.custom },
        )
      }
    }
  }

  pendingDelete?.let { preset ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      title = { Text("Delete layout?") },
      text = { Text("\"${preset.name}\" will be removed.") },
      confirmButton = {
        TextButton(
          onClick = {
            onDelete(preset)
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

/** Extend horizontally past the parent's padding, so a scrolling row can run to the screen edges. */
private fun Modifier.bleed(start: Dp, end: Dp) = layout { measurable, constraints ->
  val left = start.roundToPx()
  val extra = left + end.roundToPx()
  val placeable =
    measurable.measure(constraints.copy(minWidth = constraints.maxWidth + extra, maxWidth = constraints.maxWidth + extra))
  layout(constraints.maxWidth, placeable.height) { placeable.place(-left, 0) }
}

private fun LazyGridScope.fullWidth(content: @Composable () -> Unit) =
  item(span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun Header() {
  Column {
    Text(
      text = stringResource(R.string.app_name),
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = "Pick a layout, add photos, export",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SectionTitle(title: String, subtitle: String?) {
  Column(modifier = Modifier.padding(top = 8.dp)) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
    if (subtitle != null) {
      Spacer(Modifier.height(2.dp))
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

/** A layout thumbnail with its name. [width] null = fill the grid cell. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LayoutTile(layout: LayoutPreview, width: Dp?, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
  Column(
    modifier =
      (if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
        .clip(RoundedCornerShape(10.dp))
        .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    WallpaperCanvas(project = layout.preview, modifier = Modifier.fillMaxWidth())
    Text(
      text = layout.name,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp),
    )
  }
}

@Preview(showBackground = true, showSystemUi = true, backgroundColor = 0xFF0E0E10)
@Composable
fun MainScreenPreview() {
  val builtIns =
    LayoutTemplates.builtIns.map { (n, g) -> LayoutPreview(n, g, LayoutTemplates.createProject(n, g)) }
  WallpaperStudioTheme { MainScreen(builtIns = builtIns, customLayouts = emptyList()) }
}
