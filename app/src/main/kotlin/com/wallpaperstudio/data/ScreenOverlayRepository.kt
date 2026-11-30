package com.wallpaperstudio.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.wallpaperstudio.core.model.PhoneScreen
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/** A saved screenshot of the user's own home or lock screen, ready to draw over a wallpaper. */
data class ScreenOverlay(val file: File, val version: Long)

/** What happened to a screenshot handed to [ScreenOverlayRepository.import]. */
enum class ScreenImportResult {
  SAVED,

  /** Not saved: too little of it is black, so it was probably taken over a normal wallpaper. */
  NOT_OVER_BLACK,
}

/**
 * The user's own home and lock screens, used instead of the generic mock so a layout can be fitted
 * around their real icons and widgets.
 *
 * This is the one place the app keeps an image: a private copy of each screenshot, so it doesn't
 * have to be picked again for every wallpaper. Never photos, and it can be removed at any time.
 */
interface ScreenOverlayRepository {
  val overlays: StateFlow<Map<PhoneScreen, ScreenOverlay>>

  /**
   * Imports a screenshot taken over a black wallpaper; black becomes transparent. Unless
   * [evenIfNotBlack], a screenshot that isn't mostly black is refused, since its wallpaper would
   * cover the layout.
   */
  suspend fun import(screen: PhoneScreen, source: Uri, evenIfNotBlack: Boolean = false): ScreenImportResult

  suspend fun remove(screen: PhoneScreen)
}

class FileScreenOverlayRepository(
  private val dir: File,
  private val resolver: ContentResolver,
  /** Screenshots are scaled down to at most this width; enough for a sharp preview. */
  private val maxWidth: Int = 1080,
) : ScreenOverlayRepository {

  private val state = MutableStateFlow(scan())
  override val overlays: StateFlow<Map<PhoneScreen, ScreenOverlay>> = state.asStateFlow()

  override suspend fun import(screen: PhoneScreen, source: Uri, evenIfNotBlack: Boolean): ScreenImportResult {
    val file = fileFor(screen)
    val saved = withContext(Dispatchers.IO) {
      val bitmap = decodeScaled(source) ?: error("Couldn't read that image")
      try {
        if (!evenIfNotBlack && nearBlackShare(bitmap) < MIN_BLACK_SHARE) return@withContext false
        blackToTransparent(bitmap)
        dir.mkdirs()
        val tmp = File(dir, "${file.name}.tmp")
        tmp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (!tmp.renameTo(file)) {
          file.delete()
          tmp.renameTo(file)
        }
        true
      } finally {
        bitmap.recycle()
      }
    }
    if (!saved) return ScreenImportResult.NOT_OVER_BLACK
    state.update { it + (screen to ScreenOverlay(file, file.lastModified())) }
    return ScreenImportResult.SAVED
  }

  override suspend fun remove(screen: PhoneScreen) {
    withContext(Dispatchers.IO) { fileFor(screen).delete() }
    state.update { it - screen }
  }

  private fun fileFor(screen: PhoneScreen) = File(dir, "${screen.name.lowercase()}.png")

  private fun scan(): Map<PhoneScreen, ScreenOverlay> =
    PhoneScreen.entries
      .mapNotNull { screen ->
        val file = fileFor(screen)
        if (file.exists()) screen to ScreenOverlay(file, file.lastModified()) else null
      }
      .toMap()

  private fun decodeScaled(uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxWidth) sample *= 2
    val opts = BitmapFactory.Options().apply {
      inSampleSize = sample
      inMutable = true
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
    if (decoded.width <= maxWidth) return decoded
    val height = (decoded.height * maxWidth / decoded.width.toFloat()).roundToInt()
    val scaled = Bitmap.createScaledBitmap(decoded, maxWidth, height, true)
    if (scaled !== decoded) decoded.recycle()
    if (scaled.isMutable) return scaled
    return scaled.copy(Bitmap.Config.ARGB_8888, true).also { scaled.recycle() }
  }

  /** Share of the screenshot that is (near) black, from every 4th pixel of every 4th row. */
  private fun nearBlackShare(bitmap: Bitmap): Float {
    val w = bitmap.width
    val row = IntArray(w)
    var black = 0
    var total = 0
    for (y in 0 until bitmap.height step 4) {
      bitmap.getPixels(row, 0, w, 0, y, w, 1)
      for (x in 0 until w step 4) {
        total++
        if (isNearBlack(row[x])) black++
      }
    }
    return if (total == 0) 0f else black / total.toFloat()
  }

  private fun blackToTransparent(bitmap: Bitmap) {
    val w = bitmap.width
    val row = IntArray(w)
    for (y in 0 until bitmap.height) {
      bitmap.getPixels(row, 0, w, 0, y, w, 1)
      for (x in 0 until w) row[x] = blackToTransparent(row[x])
      bitmap.setPixels(row, 0, w, 0, y, w, 1)
    }
    bitmap.setHasAlpha(true)
  }
}

/**
 * A screenshot over a black wallpaper is mostly black even with a full grid of apps and a widget
 * or two; one over a photo or a colour almost never is.
 */
internal const val MIN_BLACK_SHARE = 0.5f

/** Black, or close enough to it to allow for compression noise. */
internal fun isNearBlack(argb: Int): Boolean =
  ((argb shr 16) and 0xFF) <= 12 && ((argb shr 8) and 0xFF) <= 12 && (argb and 0xFF) <= 12

/**
 * Turns one opaque pixel of a screenshot taken over black into a translucent one that looks the
 * same over black and lets a wallpaper show through everywhere else ("un-screen"): alpha is the
 * brightest channel and the colour is divided by it. Pure black becomes fully transparent; white
 * text and bright icons stay solid.
 */
internal fun blackToTransparent(argb: Int): Int {
  val r = (argb shr 16) and 0xFF
  val g = (argb shr 8) and 0xFF
  val b = argb and 0xFF
  val a = max(r, max(g, b))
  if (a == 0) return 0
  fun un(c: Int) = (c * 255 + a / 2) / a
  return (a shl 24) or (un(r) shl 16) or (un(g) shl 8) or un(b)
}
