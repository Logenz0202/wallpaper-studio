package com.wallpaperstudio.ui.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.core.model.PhoneScreen
import com.wallpaperstudio.ui.theme.AppIcons
import com.wallpaperstudio.ui.theme.ButtonBorderWidth

/**
 * Header button for the phone-UI overlay: shows a phone when off, a house or a padlock when the
 * home or lock screen is shown. Its menu switches screens and sets up the user's own screenshots.
 *
 * @param mine Screens the user has added their own screenshot for.
 */
@Composable
fun PhoneOverlayButton(
  shown: PhoneScreen?,
  mine: Set<PhoneScreen>,
  onShow: (PhoneScreen?) -> Unit,
  onImport: (PhoneScreen, Uri) -> Unit,
  onRemoveMine: () -> Unit,
) {
  var menuOpen by remember { mutableStateOf(false) }
  // Which screen the how-to dialog and the picker are for; saveable because the picker may
  // outlive the activity.
  var settingUp by rememberSaveable { mutableStateOf<PhoneScreen?>(null) }
  var picking by rememberSaveable { mutableStateOf<PhoneScreen?>(null) }
  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      val screen = picking
      picking = null
      if (uri != null && screen != null) onImport(screen, uri)
    }

  Box {
    val description = "Phone screen overlay: ${shown?.label ?: "off"}"
    if (shown == null) {
      IconButton(onClick = { menuOpen = true }) {
        Icon(AppIcons.Phone, contentDescription = description, tint = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    } else {
      // A coloured button, so it gets the border in its text colour like the others.
      FilledIconButton(
        onClick = { menuOpen = true },
        modifier = Modifier.border(ButtonBorderWidth, MaterialTheme.colorScheme.onPrimary, CircleShape),
      ) {
        Icon(
          if (shown == PhoneScreen.HOME) AppIcons.Home else AppIcons.Lock,
          contentDescription = description,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    DropdownMenu(
      expanded = menuOpen,
      onDismissRequest = { menuOpen = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
      MenuChoice("Off", selected = shown == null) {
        onShow(null)
        menuOpen = false
      }
      PhoneScreen.entries.forEach { screen ->
        MenuChoice(
          "${screen.label} screen",
          selected = shown == screen,
          detail = if (screen in mine) "yours" else "generic",
        ) {
          onShow(screen)
          menuOpen = false
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      PhoneScreen.entries.forEach { screen ->
        val name = screen.label.lowercase()
        DropdownMenuItem(
          text = { Text(if (screen in mine) "Replace my $name screen…" else "Use my $name screen…") },
          onClick = {
            menuOpen = false
            settingUp = screen
          },
        )
      }
      if (mine.isNotEmpty()) {
        DropdownMenuItem(
          text = { Text("Remove my screenshots", color = MaterialTheme.colorScheme.onSurfaceVariant) },
          onClick = {
            menuOpen = false
            onRemoveMine()
          },
        )
      }
    }
  }

  settingUp?.let { screen ->
    ScreenshotHowToDialog(
      screen = screen,
      onDismiss = { settingUp = null },
      onChoose = {
        settingUp = null
        picking = screen
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
      },
    )
  }
}

@Composable
private fun MenuChoice(label: String, selected: Boolean, detail: String? = null, onClick: () -> Unit) {
  DropdownMenuItem(
    text = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label)
        if (detail != null) {
          Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    },
    leadingIcon = {
      if (selected) {
        Icon(AppIcons.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
      } else {
        Box(Modifier.width(24.dp))
      }
    },
    onClick = onClick,
  )
}

@Composable
private fun ScreenshotHowToDialog(screen: PhoneScreen, onDismiss: () -> Unit, onChoose: () -> Unit) {
  val name = screen.label.lowercase()
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    title = { Text("Use my $name screen") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Step(1, "Set a plain black wallpaper on your phone for a moment.")
        Step(2, "Take a screenshot of your $name screen.")
        Step(3, "Choose it here. Black turns see-through, leaving just your icons and widgets.")
        Text(
          "Wallpaper Studio keeps a private copy of this screenshot so you only do this once. " +
            "It isn't backed up, and you can remove it from this menu at any time.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = { TextButton(onClick = onChoose) { Text("Choose screenshot") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun Step(number: Int, text: String) {
  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Text("$number.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
    Text(text, style = MaterialTheme.typography.bodyMedium)
  }
}
