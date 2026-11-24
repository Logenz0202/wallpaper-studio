package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/**
 * Represents a complete wallpaper composition project.
 */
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
    val photos: Map<String, PhotoTransform> = emptyMap() // Map of frameId -> PhotoTransform
) {
    /**
     * Gets the photo assigned to a given frame, or null if empty.
     */
    fun photoForFrame(frameId: String): PhotoTransform? = photos[frameId]

    /**
     * Creates a copy of the project with an updated frame.
     */
    fun withUpdatedFrame(updated: Frame): Project {
        return copy(
            updatedAt = System.currentTimeMillis(),
            frames = frames.map { if (it.id == updated.id) updated else it }
        )
    }

    /**
     * Assigns or updates a photo in a frame.
     */
    fun withPhoto(frameId: String, transform: PhotoTransform): Project {
        return copy(
            updatedAt = System.currentTimeMillis(),
            photos = photos + (frameId to transform)
        )
    }

    /**
     * Removes a photo from a frame while leaving the frame geometry intact.
     */
    fun withoutPhoto(frameId: String): Project {
        return copy(
            updatedAt = System.currentTimeMillis(),
            photos = photos - frameId
        )
    }
}
