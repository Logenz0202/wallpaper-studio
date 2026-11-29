package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/**
 * Which part of a photo shows in its frame: [scale] is the zoom (1 = just covers the frame) and the
 * pan offsets are fractions of the frame size. See [com.wallpaperstudio.domain.photo.PhotoFraming].
 */
@Serializable
data class PhotoTransform(
  val imageUri: String,
  val scale: Float = 1.0f,
  val panOffsetX: Float = 0f,
  val panOffsetY: Float = 0f,
)
