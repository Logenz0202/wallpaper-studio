package com.wallpaperstudio.core.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.domain.photo.PhotoFraming
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Choices made in the export sheet, the last step; editing always happens on black at 1:1. */
data class ExportOptions(
  /** ARGB fill for everything that isn't a photo: the gaps, margins and any empty frames. */
  val background: Long = 0xFF000000,
  /**
   * The home screen's wallpaper zoom to undo (1 = none). The design is shrunk by this much around
   * the centre, so once the home screen enlarges it again it looks exactly as edited.
   */
  val homeZoom: Float = 1f,
)

/** How much the design is scaled in the exported image to cancel the home screen's zoom. */
internal fun designScale(homeZoom: Float): Float = 1f / homeZoom.coerceAtLeast(1f)

/** Turns a finished project into a wallpaper image in the user's photo gallery. */
fun interface WallpaperExporter {
  /** Returns the saved image's uri. */
  suspend fun export(project: Project, options: ExportOptions): Uri
}

/**
 * Renders at the canvas' full resolution (the device's own screen) and saves a JPEG to
 * Pictures/Wallpaper Studio. Photos are read straight from their source uris; nothing is cached
 * or copied by the app.
 */
class GalleryWallpaperExporter(private val context: Context) : WallpaperExporter {

  override suspend fun export(project: Project, options: ExportOptions): Uri {
    val bitmap = render(project, options)
    try {
      return withContext(Dispatchers.IO) { save(bitmap) }
    } finally {
      bitmap.recycle()
    }
  }

  suspend fun render(project: Project, options: ExportOptions): Bitmap {
    val spec = project.canvasSpec
    val width = spec.width
    val height = spec.height
    val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(options.background.toInt())
    // Shrink the whole design around the centre to undo the home screen's zoom; the background
    // fills the wider border this leaves.
    val scale = designScale(options.homeZoom)
    canvas.scale(scale, scale, width / 2f, height / 2f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    for (frame in project.frames.sortedBy { it.zIndex }) {
      val photo = project.photoForFrame(frame.id) ?: continue // empty frames show the background
      val b = frame.bounds
      val rect = RectF(b.left * width, b.top * height, b.right * width, b.bottom * height)
      val zoom = photo.scale.coerceIn(1f, PhotoFraming.MAX_ZOOM)
      val image = load(photo.imageUri, (rect.width() * zoom).toInt(), (rect.height() * zoom).toInt()) ?: continue
      val t = PhotoFraming.clamp(photo, rect.width(), rect.height(), image.width.toFloat(), image.height.toFloat())
      try {
        val radius = frame.cornerRadiusNormalized * width
        canvas.save()
        canvas.rotate(frame.rotationDegrees, rect.centerX(), rect.centerY())
        canvas.clipPath(Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) })
        // Same as the editor preview: cover the cell, then the chosen zoom/pan.
        val cover = max(rect.width() / image.width, rect.height() / image.height) * t.scale
        val matrix =
          Matrix().apply {
            postTranslate(-image.width / 2f, -image.height / 2f)
            postScale(cover, cover)
            postTranslate(rect.centerX() + t.panOffsetX * rect.width(), rect.centerY() + t.panOffsetY * rect.height())
          }
        canvas.drawBitmap(image, matrix, paint)
        canvas.restore()
      } finally {
        image.recycle()
      }
    }
    return out
  }

  private suspend fun load(uri: String, width: Int, height: Int): Bitmap? {
    val request =
      ImageRequest.Builder(context)
        .data(uri)
        .size(width.coerceAtLeast(1), height.coerceAtLeast(1))
        .scale(Scale.FILL)
        .precision(Precision.INEXACT)
        .allowHardware(false) // software bitmap so it can be drawn into our canvas
        .build()
    val result = context.imageLoader.execute(request) as? SuccessResult ?: return null
    // Copy: the loader's bitmap may be shared with its memory cache.
    return result.image.toBitmap().copy(Bitmap.Config.ARGB_8888, false)
  }

  private fun save(bitmap: Bitmap): Uri {
    val name = "Wallpaper_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveScoped(bitmap, name) else saveLegacy(bitmap, name)
  }

  private fun saveScoped(bitmap: Bitmap, name: String): Uri {
    val resolver = context.contentResolver
    val values =
      ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$ALBUM")
        put(MediaStore.Images.Media.IS_PENDING, 1)
      }
    val uri =
      resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: error("Couldn't create the image file")
    try {
      resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        ?: error("Couldn't write the image file")
      resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
      return uri
    } catch (e: Exception) {
      resolver.delete(uri, null, null)
      throw e
    }
  }

  /** Android 9 and older: needs WRITE_EXTERNAL_STORAGE, requested by the editor before exporting. */
  @Suppress("DEPRECATION")
  private fun saveLegacy(bitmap: Bitmap, name: String): Uri {
    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), ALBUM)
    if (!dir.exists() && !dir.mkdirs()) error("Couldn't create the Pictures/$ALBUM folder")
    val file = File(dir, name)
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
    MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/jpeg"), null)
    return Uri.fromFile(file)
  }

  private companion object {
    const val ALBUM = "Wallpaper Studio"
    const val QUALITY = 95
  }
}
