package com.wallpaperstudio.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wallpaperstudio.AppGraph
import com.wallpaperstudio.core.media.rememberFramePhotoPicker
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.ui.canvas.WallpaperCanvas

@Composable
fun EditorScreen(
  projectId: String,
  onBack: () -> Unit,
  viewModel: EditorViewModel =
    viewModel(key = projectId) { EditorViewModel(projectId, AppGraph.projectRepository) },
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val picker =
    rememberFramePhotoPicker { frameId, uri -> viewModel.assignPhoto(frameId, uri.toString()) }

  when (val state = uiState) {
    EditorUiState.Loading ->
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    EditorUiState.NotFound ->
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Project not found")
      }
    is EditorUiState.Ready ->
      EditorContent(
        project = state.project,
        onBack = onBack,
        onFrameClick = { frameId -> picker.pickPhotoForFrame(frameId) },
        onFrameLongClick = { frameId -> viewModel.clearPhoto(frameId) },
      )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorContent(
  project: Project,
  onBack: () -> Unit,
  onFrameClick: (frameId: String) -> Unit,
  onFrameLongClick: (frameId: String) -> Unit,
) {
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(project.title) },
        navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        WallpaperCanvas(
          project = project,
          interactive = true,
          onFrameClick = { onFrameClick(it.id) },
          onFrameLongClick = { onFrameLongClick(it.id) },
        )
      }
      Text(
        text = "Tap a frame to choose a photo · Long-press to remove it",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}
