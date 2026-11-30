package com.wallpaperstudio.ui.editor

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.core.model.PhoneScreen
import com.wallpaperstudio.data.ScreenImportResult
import com.wallpaperstudio.ui.theme.AppIcons
import com.wallpaperstudio.ui.theme.BorderedIconContent
import com.wallpaperstudio.ui.theme.filledButtonBorder
import kotlinx.coroutines.launch

/**
 * Header button for the phone-UI overlay: shows a phone when off, a house or a padlock when the
 * home or lock screen is shown. Its menu switches screens and sets up the user's own screenshots.
 *
 * @param mine Screens the user has added their own screenshot for.
 * @param onImport Saves a picked screenshot; `evenIfNotBlack` skips the black-wallpaper check.
 */
@Composable
fun PhoneOverlayButton(
  shown: PhoneScreen?,
  mine: Set<PhoneScreen>,
  onShow: (PhoneScreen?) -> Unit,
  onImport: suspend (PhoneScreen, Uri, evenIfNotBlack: Boolean) -> ScreenImportResult,
  onRemoveMine: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var menuOpen by remember { mutableStateOf(false) }
  // Which screen the how-to dialog and the picker are for; saveable because the picker may
  // outlive the activity.
  var settingUp by rememberSaveable { mutableStateOf<PhoneScreen?>(null) }
  var picking by rememberSaveable { mutableStateOf<PhoneScreen?>(null) }
  // A screenshot that wasn't taken over black, waiting for "Choose another" or "Use anyway".
  var notBlackScreen by rememberSaveable { mutableStateOf<PhoneScreen?>(null) }
  var notBlackUri by rememberSaveable { mutableStateOf<Uri?>(null) }

  fun import(screen: PhoneScreen, uri: Uri, evenIfNotBlack: Boolean) {
    scope.launch {
      val result =
        try {
          onImport(screen, uri, evenIfNotBlack)
        } catch (e: Exception) {
          Toast.makeText(context, "Couldn't use that screenshot", Toast.LENGTH_LONG).show()
          return@launch
        }
      when (result) {
        ScreenImportResult.SAVED -> {
          onShow(screen)
          Toast.makeText(context, "Your ${screen.label.lowercase()} screen is set up", Toast.LENGTH_SHORT).show()
        }
        ScreenImportResult.NOT_OVER_BLACK -> {
          notBlackScreen = screen
          notBlackUri = uri
        }
      }
    }
  }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      val screen = picking
      picking = null
      if (uri != null && screen != null) import(screen, uri, evenIfNotBlack = false)
    }
  fun pick(screen: PhoneScreen) {
    picking = screen
    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
  }

  Box {
    val description = "Phone screen overlay: ${shown?.label ?: "off"}"
    if (shown == null) {
      IconButton(onClick = { menuOpen = true }) {
        Icon(AppIcons.Phone, contentDescription = description, tint = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    } else {
      // A coloured button, so it gets the border in its text colour like the others.
      FilledIconButton(onClick = { menuOpen = true }) {
        BorderedIconContent(filledButtonBorder()) {
          Icon(
            if (shown == PhoneScreen.HOME) AppIcons.Home else AppIcons.Lock,
            contentDescription = description,
            modifier = Modifier.size(20.dp),
          )
        }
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
        pick(screen)
      },
    )
  }

  val rejectedScreen = notBlackScreen
  val rejectedUri = notBlackUri
  if (rejectedScreen != null && rejectedUri != null) {
    val clear = {
      notBlackScreen = null
      notBlackUri = null
    }
    NotBlackDialog(
      onChooseAnother = {
        clear()
        pick(rejectedScreen)
      },
      onUseAnyway = {
        clear()
        import(rejectedScreen, rejectedUri, evenIfNotBlack = true)
      },
      onDismiss = clear,
    )
  }
}

/** The black-wallpaper rule, stated up front: the one thing that makes this work. */
@Composable
private fun BlackWallpaperNote() {
  Surface(
    color = MaterialTheme.colorScheme.primaryContainer,
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
  ) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text("Only works over a black wallpaper", style = MaterialTheme.typography.titleSmall)
      Text(
        "Black turns see-through. Any other wallpaper stays in the screenshot and covers your layout.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun NotBlackDialog(onChooseAnother: () -> Unit, onUseAnyway: () -> Unit, onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    title = { Text("Not a black wallpaper?") },
    text = {
      Text(
        "Most of this screenshot isn't black, so its wallpaper would cover your layout. Set a plain " +
          "black wallpaper, take a new screenshot and choose that one.",
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = { TextButton(onClick = onChooseAnother) { Text("Choose another") } },
    dismissButton = { TextButton(onClick = onUseAnyway) { Text("Use anyway") } },
  )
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
        BlackWallpaperNote()
        Step(1, "Set a plain black wallpaper on your phone, just for now.")
        Step(2, "Take a screenshot of your $name screen.")
        Step(3, "Choose it here, then switch your wallpaper back.")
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
