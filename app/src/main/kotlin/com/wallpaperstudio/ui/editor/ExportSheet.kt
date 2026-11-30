package com.wallpaperstudio.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.core.export.WallpaperTarget
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.ui.canvas.WallpaperCanvas
import com.wallpaperstudio.ui.theme.filledButtonBorder
import kotlin.math.roundToInt

/** A background colour offered at export. */
data class BackgroundSwatch(val name: String, val argb: Long)

/** Black first (the editing colour and the default), then darks, then lights. */
val BackgroundSwatches =
  listOf(
    BackgroundSwatch("Black", 0xFF000000),
    BackgroundSwatch("Graphite", 0xFF1E1B19),
    BackgroundSwatch("Slate", 0xFF3A4150),
    BackgroundSwatch("Navy", 0xFF1B2A41),
    BackgroundSwatch("Forest", 0xFF2F4A3A),
    BackgroundSwatch("Terracotta", 0xFFC46A4A),
    BackgroundSwatch("White", 0xFFFFFFFF),
    BackgroundSwatch("Sand", 0xFFE8DCC8),
    BackgroundSwatch("Sage", 0xFF9CAF88),
    BackgroundSwatch("Sky", 0xFF8EC5E8),
    BackgroundSwatch("Blush", 0xFFE8B4B8),
    BackgroundSwatch("Orange", 0xFFFA7C20),
  )

private const val SWATCHES_PER_ROW = 3

/**
 * The last step before export: pick the background colour. The editor always works on black;
 * the colour only fills what isn't a photo (gaps, margins, empty frames), however dark the photos
 * themselves are, since the layout knows where every frame is.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
  project: Project,
  background: Long,
  onBackgroundChange: (Long) -> Unit,
  /** This phone's home-screen wallpaper zoom; the switch below only shows when there is one. */
  homeZoom: Float,
  matchHomeZoom: Boolean,
  onMatchHomeZoomChange: (Boolean) -> Unit,
  /** Save the image to Pictures/Wallpaper Studio. */
  onSave: () -> Unit,
  /** Apply it as the phone's wallpaper straight away. */
  onSetWallpaper: (WallpaperTarget) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  // Exactly what the export draws: empty frames are left out and show the background.
  val preview =
    project.copy(
      canvasSpec = project.canvasSpec.copy(backgroundColor = background),
      frames = project.frames.filter { project.photoForFrame(it.id) != null },
    )
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Background", style = MaterialTheme.typography.titleMedium)
        Text(
          "Fills the gaps, margins and any empty frames. Photos stay as they are.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        WallpaperCanvas(project = preview, modifier = Modifier.height(260.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          BackgroundSwatches.chunked(SWATCHES_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              row.forEach { swatch ->
                Swatch(swatch, selected = swatch.argb == background) { onBackgroundChange(swatch.argb) }
              }
            }
          }
          Text(
            BackgroundSwatches.firstOrNull { it.argb == background }?.name.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (homeZoom > 1.001f) {
        HomeZoomSwitch(homeZoom, matchHomeZoom, onMatchHomeZoomChange)
      }
      Spacer(Modifier.height(4.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onSave, modifier = Modifier.weight(1f)) { Text("Save to gallery") }
        SetWallpaperButton(onSetWallpaper, Modifier.weight(1f))
      }
    }
  }
}

/** Asks which screen(s) before applying. */
@Composable
private fun SetWallpaperButton(onSet: (WallpaperTarget) -> Unit, modifier: Modifier = Modifier) {
  var choosing by remember { mutableStateOf(false) }
  Box(modifier) {
    Button(onClick = { choosing = true }, border = filledButtonBorder(), modifier = Modifier.fillMaxWidth()) {
      Text("Set as wallpaper")
    }
    DropdownMenu(
      expanded = choosing,
      onDismissRequest = { choosing = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
      WallpaperTarget.entries.forEach { target ->
        DropdownMenuItem(
          text = { Text(target.label) },
          onClick = {
            choosing = false
            onSet(target)
          },
        )
      }
    }
  }
}

@Composable
private fun HomeZoomSwitch(homeZoom: Float, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  val percent = ((homeZoom - 1f) * 100).roundToInt()
  Row(
    modifier = Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text("Match home screen zoom", style = MaterialTheme.typography.bodyLarge)
      Text(
        "This phone shows the home-screen wallpaper $percent% larger. The home-screen image is " +
          "shrunk to match, so it looks exactly like this. Turn off if your sides look too wide.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = null, // the whole row toggles
      colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
    )
  }
}

@Composable
private fun Swatch(swatch: BackgroundSwatch, selected: Boolean, onClick: () -> Unit) {
  // Selected: an orange ring with a gap, so it reads on any swatch colour.
  Box(
    modifier =
      Modifier.size(40.dp)
        .border(2.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
        .padding(4.dp)
        .clip(CircleShape)
        .background(Color(swatch.argb))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        .clickable(role = Role.RadioButton, onClick = onClick)
        .semantics {
          contentDescription = swatch.name
          this.selected = selected
        }
  )
}
