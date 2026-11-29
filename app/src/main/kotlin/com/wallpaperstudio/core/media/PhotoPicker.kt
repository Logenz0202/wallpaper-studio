package com.wallpaperstudio.core.media

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable

/** Launches the system photo picker for a specific frame. */
class FramePhotoPickerState(private val launchPicker: (frameId: String) -> Unit) {
  fun pickPhotoForFrame(frameId: String) = launchPicker(frameId)
}

/**
 * Remember a photo picker launcher for wallpaper frames.
 *
 * Photos are only referenced for the current session: the app keeps no copies, thumbnails or
 * long-lived permissions. They're picked again each time a wallpaper is made.
 *
 * @param onPhotoAssigned Called with the target frame id and the selected image uri.
 */
@Composable
fun rememberFramePhotoPicker(onPhotoAssigned: (frameId: String, uri: Uri) -> Unit): FramePhotoPickerState {
  // Saveable: the activity may be recreated while the system picker is in front.
  val targetFrameId = rememberSaveable { mutableStateOf<String?>(null) }

  val pickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      val frameId = targetFrameId.value
      if (uri != null && frameId != null) onPhotoAssigned(frameId, uri)
      targetFrameId.value = null
    }

  return remember(pickerLauncher) {
    FramePhotoPickerState { frameId ->
      targetFrameId.value = frameId
      pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
  }
}
