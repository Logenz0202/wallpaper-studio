package com.wallpaperstudio.ui.main

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.domain.templates.LayoutTemplates
import com.wallpaperstudio.ui.canvas.WallpaperCanvas
import com.wallpaperstudio.ui.theme.WallpaperStudioTheme

@Composable
fun MainScreen(
  onOpenProject: (projectId: String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel { MainScreenViewModel(AppGraph.projectRepository) },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  when (val state = uiState) {
    MainScreenUiState.Loading ->
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(strokeWidth = 2.dp)
      }
    is MainScreenUiState.Success ->
      MainScreen(projects = state.projects, onOpenProject = onOpenProject, modifier = modifier)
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
  onOpenProject: (projectId: String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val insets = WindowInsets.safeDrawing.asPaddingValues()
  val layoutDirection = LocalLayoutDirection.current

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
    item(span = { GridItemSpan(maxLineSpan) }) { Header() }
    items(projects, key = { it.id }) { project ->
      ProjectCard(project = project, onClick = { onOpenProject(project.id) })
    }
  }
}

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
private fun ProjectCard(project: Project, onClick: () -> Unit) {
  Column(
    modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    WallpaperCanvas(project = project, modifier = Modifier.fillMaxWidth())
    Text(
      text = project.title,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 2.dp, bottom = 2.dp),
    )
  }
}

@Preview(showBackground = true, showSystemUi = true, backgroundColor = 0xFF0E0E10)
@Composable
fun MainScreenPreview() {
  WallpaperStudioTheme {
    MainScreen(
      listOf(
        LayoutTemplates.createCascade(),
        LayoutTemplates.createCascadingStaggered(),
        LayoutTemplates.createAsymmetricalHero(),
        LayoutTemplates.createVerticalStrips(),
      )
    )
  }
}
