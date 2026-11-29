package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/** A wallpaper being made: a layout's frames plus the photos placed in them. */
@Serializable
data class Project(
  val id: String,
  val title: String = "Untitled Wallpaper",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val canvasSpec: CanvasSpec = CanvasSpec(),
  /** The editable layout the [frames] are generated from (null for hand-placed frames). */
  val grid: GridSpec? = null,
  /** The custom layout this project was started from, so edits can be saved back to it. */
  val sourcePresetId: String? = null,
  val frames: List<Frame> = emptyList(),
  /** Photos keyed by frame id. */
  val photos: Map<String, PhotoTransform> = emptyMap(),
) {
  fun photoForFrame(frameId: String): PhotoTransform? = photos[frameId]

  /** Assigns or updates the photo in a frame. */
  fun withPhoto(frameId: String, transform: PhotoTransform): Project =
    copy(updatedAt = System.currentTimeMillis(), photos = photos + (frameId to transform))

  /** Removes a frame's photo, leaving the frame itself in place. */
  fun withoutPhoto(frameId: String): Project =
    copy(updatedAt = System.currentTimeMillis(), photos = photos - frameId)
}
