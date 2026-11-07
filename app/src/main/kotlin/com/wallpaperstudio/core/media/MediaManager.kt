package com.wallpaperstudio.core.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

/**
 * Handles media permissions and URI persistence for selected photos.
 */
object MediaManager {
    private const val TAG = "MediaManager"

    /**
     * Attempts to acquire persistable read permission for an image URI.
     * This ensures the wallpaper composition can access the photo across app restarts.
     *
     * Returns true if persistable permission was successfully taken, or false otherwise.
     */
    fun takePersistableUriPermission(context: Context, uri: Uri): Boolean {
        return try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
            Log.d(TAG, "Persistable read permission taken for URI: $uri")
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Failed to take persistable URI permission (URI may not support persistence): $uri", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error taking persistable URI permission for: $uri", e)
            false
        }
    }

    /**
     * Checks if the given URI is readable by the app.
     */
    fun isUriReadable(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { true } ?: false
        } catch (e: Exception) {
            Log.w(TAG, "URI not readable: $uri", e)
            false
        }
    }
}
