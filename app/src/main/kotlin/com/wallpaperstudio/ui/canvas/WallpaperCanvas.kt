package com.wallpaperstudio.ui.canvas

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.wallpaperstudio.core.model.Frame
import com.wallpaperstudio.core.model.PhotoTransform
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.ui.theme.AppIcons
import com.wallpaperstudio.ui.theme.FrameSelected

/**
 * Renders a [Project] composition at whatever size it is given, preserving the canvas aspect ratio.
 *
 * Frame geometry is normalized (0..1) against the canvas, so the same project renders identically
 * as a gallery thumbnail and in the full editor.
 *
 * @param interactive When true, frames respond to taps.
 * @param showAddHints Show a "+" in empty frames (photo editing); off while editing the layout.
 * @param selectedFrameIds Frames drawn as selected (layout editing).
 */
@Composable
fun WallpaperCanvas(
  project: Project,
  modifier: Modifier = Modifier,
  interactive: Boolean = false,
  onFrameClick: (Frame) -> Unit = {},
  onFrameLongClick: (Frame) -> Unit = {},
  showAddHints: Boolean = interactive,
  selectedFrameIds: Set<String> = emptySet(),
) {
  val spec = project.canvasSpec
  BoxWithConstraints(
    modifier = modifier.aspectRatio(spec.aspectRatio, matchHeightConstraintsFirst = true)
  ) {
    val canvasWidth = maxWidth
    val canvasHeight = maxHeight
    // Everything is a uniform scale of the real screen, including its rounded display corners.
    val cornerFraction =
      if (spec.cornerRadius > 0f && spec.width > 0) spec.cornerRadius / spec.width
      else DEFAULT_CORNER_FRACTION
    val canvasShape = RoundedCornerShape(canvasWidth * cornerFraction)
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clip(canvasShape)
          .background(Color(spec.backgroundColor))
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, canvasShape)
    ) {
      project.frames
        .sortedBy { it.zIndex }
        .forEach { frame ->
          FrameView(
            frame = frame,
            photo = project.photoForFrame(frame.id),
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            interactive = interactive,
            showAddHint = showAddHints,
            selected = frame.id in selectedFrameIds,
            onClick = { onFrameClick(frame) },
            onLongClick = { onFrameLongClick(frame) },
          )
        }
    }
  }
}

/** Typical phone display corner radius as a fraction of screen width, used when the device doesn't report one. */
private const val DEFAULT_CORNER_FRACTION = 0.1f

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FrameView(
  frame: Frame,
  photo: PhotoTransform?,
  canvasWidth: Dp,
  canvasHeight: Dp,
  interactive: Boolean,
  showAddHint: Boolean,
  selected: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  val b = frame.bounds
  // Corner radius is normalized against canvas width so it scales with the preview.
  val shape = RoundedCornerShape(canvasWidth * frame.cornerRadiusNormalized)

  var frameModifier =
    Modifier.offset(x = canvasWidth * b.left, y = canvasHeight * b.top)
      .size(width = canvasWidth * b.width, height = canvasHeight * b.height)
      .graphicsLayer { rotationZ = frame.rotationDegrees }
      .clip(shape)
      .background(
        if (selected) FrameSelected
        else MaterialTheme.colorScheme.surfaceVariant
      )

  if (selected) {
    frameModifier = frameModifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
  } else if (frame.borderWidth > 0f) {
    frameModifier = frameModifier.border(frame.borderWidth.dp, Color(frame.borderColor), shape)
  }
  if (interactive) {
    frameModifier = frameModifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
  }

  Box(modifier = frameModifier, contentAlignment = Alignment.Center) {
    if (photo != null) {
      AsyncImage(
        model = photo.imageUri,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxSize().graphicsLayer {
            scaleX = photo.scale
            scaleY = photo.scale
            // Pan offsets are normalized against the frame size.
            translationX = photo.panOffsetX * size.width
            translationY = photo.panOffsetY * size.height
            rotationZ = photo.rotationDegrees
          },
      )
    } else if (showAddHint) {
      Icon(
        imageVector = AppIcons.Add,
        contentDescription = "Add photo",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}
