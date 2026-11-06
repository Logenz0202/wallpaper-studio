package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/**
 * Transformations applied to an image inside a frame (zoom, pan, rotation).
 */
@Serializable
data class PhotoTransform(
    val imageUri: String,
    val scale: Float = 1.0f,
    val panOffsetX: Float = 0f,
    val panOffsetY: Float = 0f,
    val rotationDegrees: Float = 0f
)
