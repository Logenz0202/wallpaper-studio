package com.wallpaperstudio.ui.canvas

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.wallpaperstudio.core.model.Frame
import com.wallpaperstudio.core.model.PhotoTransform
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.domain.photo.PhotoFraming
import com.wallpaperstudio.ui.theme.AppIcons
import kotlin.math.roundToInt

/**
 * Renders a [Project] composition at whatever size it is given, preserving the canvas aspect ratio.
 *
 * Frame geometry is normalized (0..1) against the canvas, so the same project renders identically
 * as a gallery thumbnail and in the full editor.
 *
 * @param interactive When true, frames respond to taps.
 * @param showAddHints Show a "+" in empty frames (photo editing); off while editing the layout.
 * @param selectedFrameIds Frames drawn as selected (layout editing).
 * @param onPhotoAdjust When set, photos can be dragged and pinched to choose which part shows.
 * @param onFrameDoubleClick When set, double-tapping a frame calls it (e.g. reset the photo).
 * @param overlay Drawn over the frames, clipped to the screen shape (e.g. a home-screen preview).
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
  onPhotoAdjust: ((Frame, PhotoTransform) -> Unit)? = null,
  onFrameDoubleClick: ((Frame) -> Unit)? = null,
  overlay: (@Composable BoxScope.() -> Unit)? = null,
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
            onDoubleClick = onFrameDoubleClick?.let { { it(frame) } },
            onAdjust = onPhotoAdjust?.let { { t: PhotoTransform -> it(frame, t) } },
          )
        }
      overlay?.invoke(this)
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
  onDoubleClick: (() -> Unit)?,
  onAdjust: ((PhotoTransform) -> Unit)?,
) {
  val b = frame.bounds
  val cellW = canvasWidth * b.width
  val cellH = canvasHeight * b.height
  val density = LocalDensity.current
  val cellWPx = with(density) { cellW.toPx() }
  val cellHPx = with(density) { cellH.toPx() }
  // Corner radius is normalized against canvas width so it scales with the preview.
  val shape = RoundedCornerShape(canvasWidth * frame.cornerRadiusNormalized)

  // Intrinsic photo size, known once loaded; needed to keep the cell covered.
  var imageSize by remember(photo?.imageUri) { mutableStateOf<IntSize?>(null) }
  // Transform while a gesture is running, so fast moves don't wait for the round trip to the
  // ViewModel; dropped as soon as the stored transform changes from elsewhere (e.g. reset).
  val live = remember { mutableStateOf<PhotoTransform?>(null) }
  LaunchedEffect(photo) { if (photo != live.value) live.value = null }
  val currentPhoto by rememberUpdatedState(photo)

  var frameModifier =
    Modifier.offset(x = canvasWidth * b.left, y = canvasHeight * b.top)
      .size(width = cellW, height = cellH)
      .graphicsLayer { rotationZ = frame.rotationDegrees }
      .clip(shape)
      .background(if (selected) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant)

  if (selected) {
    frameModifier = frameModifier.border(2.dp, MaterialTheme.colorScheme.tertiary, shape)
  }
  if (interactive) {
    frameModifier =
      frameModifier.combinedClickable(onClick = onClick, onLongClick = onLongClick, onDoubleClick = onDoubleClick)
  }
  val size = imageSize
  if (interactive && onAdjust != null && photo != null && size != null) {
    frameModifier =
      frameModifier.pointerInput(photo.imageUri, size, cellWPx, cellHPx) {
        detectTransformGestures { centroid, pan, zoom, _ ->
          val base = live.value ?: currentPhoto ?: return@detectTransformGestures
          val next =
            PhotoFraming.applyGesture(
              base,
              cellWPx,
              cellHPx,
              size.width.toFloat(),
              size.height.toFloat(),
              centroidX = centroid.x - cellWPx / 2f,
              centroidY = centroid.y - cellHPx / 2f,
              panX = pan.x,
              panY = pan.y,
              zoom = zoom,
            )
          live.value = next
          onAdjust(next)
        }
      }
  }

  Box(modifier = frameModifier, contentAlignment = Alignment.Center) {
    if (photo != null) {
      val shown = live.value ?: photo
      val imageModifier =
        if (size == null) {
          Modifier.fillMaxSize()
        } else {
          // Lay the whole photo out at its zoomed size and shift it; the cell clips the rest.
          val t = PhotoFraming.clamp(shown, cellWPx, cellHPx, size.width.toFloat(), size.height.toFloat())
          val (w, h) = PhotoFraming.relativeSize(cellWPx, cellHPx, size.width.toFloat(), size.height.toFloat(), t.scale)
          Modifier.requiredSize(cellW * w, cellH * h).offset {
            IntOffset((t.panOffsetX * cellWPx).roundToInt(), (t.panOffsetY * cellHPx).roundToInt())
          }
        }
      AsyncImage(
        model = photo.imageUri,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        onSuccess = { state -> imageSize = IntSize(state.result.image.width, state.result.image.height) },
        modifier = imageModifier,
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
