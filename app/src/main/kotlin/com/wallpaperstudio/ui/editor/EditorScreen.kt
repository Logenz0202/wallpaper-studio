package com.wallpaperstudio.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.wallpaperstudio.ui.theme.AppIcons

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
        onFrameClick = { frameId -> picker.pickPhotoForFrame(frameId) },
        onFrameLongClick = { frameId -> viewModel.clearPhoto(frameId) },
      )
  }
}

@Composable
private fun EditorContent(
  project: Project,
  onBack: () -> Unit,
  onFrameClick: (frameId: String) -> Unit,
  onFrameLongClick: (frameId: String) -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(AppIcons.Back, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
      }
      Text(
        text = project.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }

    Box(
      modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      WallpaperCanvas(
        project = project,
        interactive = true,
        onFrameClick = { onFrameClick(it.id) },
        onFrameLongClick = { onFrameLongClick(it.id) },
      )
    }

    Text(
      text =
        if (project.photos.isEmpty()) "Tap a frame to add a photo"
        else "Tap to replace · Hold to remove",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
    )
  }
}
