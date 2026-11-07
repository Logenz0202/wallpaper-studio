package com.wallpaperstudio.core.media

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * State holder and launcher for assigning photos to specific frames.
 */
class FramePhotoPickerState(
    private val launchPicker: (frameId: String) -> Unit
) {
    fun pickPhotoForFrame(frameId: String) {
        launchPicker(frameId)
    }
}

/**
 * Remember a photo picker launcher specifically for wallpaper frames.
 *
 * Automatically takes persistable URI permission so the chosen image remains
 * readable across app launches and device reboots.
 *
 * @param onPhotoAssigned Callback invoked with the target frame ID and the selected image URI.
 */
@Composable
fun rememberFramePhotoPicker(
    onPhotoAssigned: (frameId: String, uri: Uri) -> Unit
): FramePhotoPickerState {
    val context = LocalContext.current
    val targetFrameId = remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val frameId = targetFrameId.value
        if (uri != null && frameId != null) {
            MediaManager.takePersistableUriPermission(context, uri)
            onPhotoAssigned(frameId, uri)
        }
        targetFrameId.value = null
    }

    return remember(pickerLauncher) {
        FramePhotoPickerState(
            launchPicker = { frameId ->
                targetFrameId.value = frameId
                pickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }
}
