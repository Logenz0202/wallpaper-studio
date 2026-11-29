package com.wallpaperstudio.ui.preview

import android.graphics.BitmapFactory
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.core.model.PhoneScreen
import com.wallpaperstudio.data.ScreenOverlay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The phone's own UI drawn over a wallpaper preview, so a layout can be fitted around it.
 *
 * Shows the user's own screenshot when they've added one ([custom]); otherwise a generic stand-in
 * with a status bar, clock, app icons and dock (or the lock screen's clock and shortcuts).
 *
 * Fills its parent, which must be the canvas, and never handles touches, so frames underneath stay
 * usable. The stand-in is laid out in "phone dp" and scaled to the canvas width, so it keeps a real
 * phone's proportions at any preview size.
 */
@Composable
fun PhoneScreenOverlay(screen: PhoneScreen, custom: ScreenOverlay?, modifier: Modifier = Modifier) {
  if (custom != null) {
    val image by
      produceState<ImageBitmap?>(null, custom) {
        value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(custom.file.path)?.asImageBitmap() }
      }
    image?.let {
      // Stretched to the canvas: a screenshot of the target phone has exactly its proportions.
      Image(it, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = modifier.fillMaxSize())
    }
    return
  }
  BoxWithConstraints(modifier.fillMaxSize()) {
    val scale = PhoneScale(maxWidth.value / PHONE_WIDTH_DP, LocalDensity.current)
    val time = rememberClockTexts()
    when (screen) {
      PhoneScreen.HOME -> HomeScreen(scale, time)
      PhoneScreen.LOCK -> LockScreen(scale, time)
    }
  }
}

/** Typical width of a phone screen in dp; the overlay is designed at this size. */
private const val PHONE_WIDTH_DP = 400f

/** Converts design sizes (phone dp) to the preview's actual size. */
private class PhoneScale(val factor: Float, private val density: Density) {
  fun dp(value: Float): Dp = (value * factor).dp

  // Through dp, so the system font size can't make the mock UI disagree with the mock screen.
  fun sp(value: Float): TextUnit = with(density) { dp(value).toSp() }
}

private data class ClockTexts(val time: String, val date: String)

@Composable
private fun rememberClockTexts(): ClockTexts {
  val context = LocalContext.current
  return remember {
    val now = Date()
    val pattern = if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm"
    ClockTexts(
      time = SimpleDateFormat(pattern, Locale.getDefault()).format(now),
      date = SimpleDateFormat("EEE, d MMMM", Locale.getDefault()).format(now),
    )
  }
}

private val OnWallpaper = Color.White
private val TextShadow = Shadow(color = Color.Black.copy(alpha = 0.45f), offset = Offset(0f, 1f), blurRadius = 6f)

private fun PhoneScale.text(size: Float, weight: FontWeight = FontWeight.Normal) =
  TextStyle(color = OnWallpaper, fontSize = sp(size), fontWeight = weight, shadow = TextShadow)

// ---- Home screen

private data class AppIcon(val name: String, val color: Color, val glyph: Glyph)

private enum class Glyph { PHONE, BUBBLE, CAMERA, PICTURE, GEAR, PIN, NOTE, MAIL, GLOBE, CLOCK, PLAY, STORE }

private val gridApps =
  listOf(
    AppIcon("Calendar", Color(0xFF3F7DE8), Glyph.CLOCK),
    AppIcon("Gallery", Color(0xFFE5486D), Glyph.PICTURE),
    AppIcon("Maps", Color(0xFF2EA66B), Glyph.PIN),
    AppIcon("Music", Color(0xFFF07A2A), Glyph.NOTE),
    AppIcon("Mail", Color(0xFF4F63D9), Glyph.MAIL),
    AppIcon("Store", Color(0xFF16A3B8), Glyph.STORE),
    AppIcon("Video", Color(0xFFD9433B), Glyph.PLAY),
    AppIcon("Settings", Color(0xFF6E737D), Glyph.GEAR),
  )

private val dockApps =
  listOf(
    AppIcon("Phone", Color(0xFF34B356), Glyph.PHONE),
    AppIcon("Messages", Color(0xFF3B8CF0), Glyph.BUBBLE),
    AppIcon("Browser", Color(0xFF7A5AF0), Glyph.GLOBE),
    AppIcon("Camera", Color(0xFF555A63), Glyph.CAMERA),
  )

@Composable
private fun HomeScreen(s: PhoneScale, time: ClockTexts) {
  Column(Modifier.fillMaxSize()) {
    StatusBar(s, time = time.time)
    // Clock widget
    Column(
      Modifier.fillMaxWidth().padding(top = s.dp(44f)),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(time.time, style = s.text(68f, FontWeight.Light))
      Text(time.date, style = s.text(16f, FontWeight.Medium))
    }
    Spacer(Modifier.weight(1f))
    // Two rows of apps, then page dots, then the dock
    gridApps.chunked(4).forEach { row ->
      AppRow(s, row, labels = true)
      Spacer(Modifier.height(s.dp(18f)))
    }
    PageDots(s, Modifier.align(Alignment.CenterHorizontally).padding(vertical = s.dp(10f)))
    AppRow(s, dockApps, labels = false)
    NavHandle(s, Modifier.align(Alignment.CenterHorizontally).padding(top = s.dp(22f), bottom = s.dp(10f)))
  }
}

@Composable
private fun AppRow(s: PhoneScale, apps: List<AppIcon>, labels: Boolean) {
  Row(Modifier.fillMaxWidth().padding(horizontal = s.dp(20f)), horizontalArrangement = Arrangement.SpaceBetween) {
    apps.forEach { app ->
      Column(Modifier.width(s.dp(76f)), horizontalAlignment = Alignment.CenterHorizontally) {
        AppIconView(app, Modifier.size(s.dp(58f)))
        if (labels) {
          Spacer(Modifier.height(s.dp(6f)))
          Text(app.name, style = s.text(12.5f), maxLines = 1, textAlign = TextAlign.Center)
        }
      }
    }
  }
}

@Composable
private fun PageDots(s: PhoneScale, modifier: Modifier) {
  Row(modifier, horizontalArrangement = Arrangement.spacedBy(s.dp(6f))) {
    repeat(3) { i ->
      Box(
        Modifier.size(s.dp(6f))
          .background(OnWallpaper.copy(alpha = if (i == 0) 0.95f else 0.45f), CircleShape)
      )
    }
  }
}

/** A generic app icon: coloured squircle with a simple white symbol. */
@Composable
private fun AppIconView(app: AppIcon, modifier: Modifier) {
  Canvas(modifier) {
    drawRoundRect(app.color, cornerRadius = CornerRadius(size.minDimension * 0.3f))
    drawGlyph(app.glyph, Color.White)
  }
}

private fun DrawScope.drawGlyph(glyph: Glyph, c: Color) {
  val w = size.width
  val stroke = Stroke(width = w * 0.075f)
  val center = Offset(w / 2f, size.height / 2f)
  fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float = 0.06f, filled: Boolean = true) =
    drawRoundRect(
      c,
      Offset(w * l, w * t),
      Size(w * (r - l), w * (b - t)),
      CornerRadius(w * rad),
      style = if (filled) Fill else stroke,
    )
  when (glyph) {
    Glyph.PHONE -> {
      // Handset: a thick arc bowing towards the bottom-left, with a pad at each end.
      val r = w * 0.27f
      val c0 = Offset(w * 0.64f, w * 0.36f)
      drawArc(
        c,
        95f,
        80f,
        false,
        Offset(c0.x - r, c0.y - r),
        Size(r * 2, r * 2),
        style = Stroke(width = w * 0.13f, cap = StrokeCap.Round),
      )
      drawCircle(c, w * 0.1f, Offset(c0.x + r * cos(95f), c0.y + r * sin(95f)))
      drawCircle(c, w * 0.1f, Offset(c0.x + r * cos(175f), c0.y + r * sin(175f)))
    }
    Glyph.BUBBLE -> {
      rr(0.24f, 0.28f, 0.76f, 0.64f, 0.18f)
      drawPath(Path().apply { moveTo(w * 0.34f, w * 0.6f); lineTo(w * 0.3f, w * 0.76f); lineTo(w * 0.48f, w * 0.62f) }, c)
    }
    Glyph.CAMERA -> {
      rr(0.22f, 0.34f, 0.78f, 0.72f, 0.1f)
      rr(0.38f, 0.26f, 0.6f, 0.36f, 0.04f)
      drawCircle(Color.Black.copy(alpha = 0.35f), w * 0.12f, Offset(w / 2f, w * 0.53f))
    }
    Glyph.PICTURE -> {
      rr(0.24f, 0.28f, 0.76f, 0.72f, 0.08f, filled = false)
      drawPath(
        Path().apply { moveTo(w * 0.3f, w * 0.66f); lineTo(w * 0.45f, w * 0.46f); lineTo(w * 0.56f, w * 0.58f); lineTo(w * 0.62f, w * 0.52f); lineTo(w * 0.7f, w * 0.66f); close() },
        c,
      )
      drawCircle(c, w * 0.05f, Offset(w * 0.62f, w * 0.38f))
    }
    Glyph.GEAR -> {
      for (i in 0 until 8) {
        val a = Math.toRadians(i * 45.0)
        drawLine(c, center, Offset(center.x + (w * 0.27f * Math.cos(a)).toFloat(), center.y + (w * 0.27f * Math.sin(a)).toFloat()), w * 0.1f)
      }
      drawCircle(c, w * 0.2f, center)
      drawCircle(Color.Black.copy(alpha = 0.3f), w * 0.08f, center)
    }
    Glyph.PIN -> {
      drawCircle(c, w * 0.16f, Offset(w / 2f, w * 0.42f))
      drawPath(Path().apply { moveTo(w * 0.36f, w * 0.48f); lineTo(w * 0.5f, w * 0.76f); lineTo(w * 0.64f, w * 0.48f); close() }, c)
      drawCircle(Color.Black.copy(alpha = 0.3f), w * 0.06f, Offset(w / 2f, w * 0.42f))
    }
    Glyph.NOTE -> {
      drawCircle(c, w * 0.09f, Offset(w * 0.4f, w * 0.66f))
      drawLine(c, Offset(w * 0.48f, w * 0.66f), Offset(w * 0.48f, w * 0.26f), w * 0.07f)
      drawLine(c, Offset(w * 0.48f, w * 0.28f), Offset(w * 0.66f, w * 0.36f), w * 0.07f)
    }
    Glyph.MAIL -> {
      rr(0.22f, 0.3f, 0.78f, 0.7f, 0.06f, filled = false)
      drawPath(Path().apply { moveTo(w * 0.24f, w * 0.33f); lineTo(w * 0.5f, w * 0.53f); lineTo(w * 0.76f, w * 0.33f) }, c, style = stroke)
    }
    Glyph.GLOBE -> {
      drawCircle(c, w * 0.26f, center, style = stroke)
      drawOval(c, Offset(w * 0.39f, w * 0.24f), Size(w * 0.22f, w * 0.52f), style = stroke)
      drawLine(c, Offset(w * 0.25f, w * 0.5f), Offset(w * 0.75f, w * 0.5f), w * 0.07f)
    }
    Glyph.CLOCK -> {
      drawCircle(c, w * 0.26f, center, style = stroke)
      drawLine(c, center, Offset(w * 0.5f, w * 0.34f), w * 0.07f)
      drawLine(c, center, Offset(w * 0.62f, w * 0.56f), w * 0.07f)
    }
    Glyph.PLAY ->
      drawPath(Path().apply { moveTo(w * 0.38f, w * 0.28f); lineTo(w * 0.72f, w * 0.5f); lineTo(w * 0.38f, w * 0.72f); close() }, c)
    Glyph.STORE -> {
      rr(0.26f, 0.38f, 0.74f, 0.74f, 0.06f)
      drawArc(c, 180f, 180f, false, Offset(w * 0.38f, w * 0.24f), Size(w * 0.24f, w * 0.28f), style = stroke)
    }
  }
}

private fun cos(degrees: Float) = kotlin.math.cos(Math.toRadians(degrees.toDouble())).toFloat()

private fun sin(degrees: Float) = kotlin.math.sin(Math.toRadians(degrees.toDouble())).toFloat()

// ---- Lock screen

@Composable
private fun LockScreen(s: PhoneScale, time: ClockTexts) {
  Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
      StatusBar(s, time = null)
      Column(
        Modifier.fillMaxWidth().padding(top = s.dp(18f)),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        LockGlyph(s)
        Spacer(Modifier.height(s.dp(28f)))
        Text(time.date, style = s.text(17f, FontWeight.Medium))
        Text(time.time, style = s.text(104f, FontWeight.Light), modifier = Modifier.padding(top = s.dp(2f)))
      }
      Spacer(Modifier.weight(1f))
      // Fingerprint target and the two corner shortcuts
      FingerprintGlyph(s, Modifier.align(Alignment.CenterHorizontally).padding(bottom = s.dp(26f)))
      Row(
        Modifier.fillMaxWidth().padding(horizontal = s.dp(28f)).padding(bottom = s.dp(30f)),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        LockShortcut(s, Glyph.PHONE)
        LockShortcut(s, Glyph.CAMERA)
      }
    }
  }
}

@Composable
private fun LockGlyph(s: PhoneScale) {
  Canvas(Modifier.size(width = s.dp(14f), height = s.dp(18f))) {
    val w = size.width
    drawArc(
      OnWallpaper,
      180f,
      180f,
      false,
      Offset(w * 0.18f, 0f),
      Size(w * 0.64f, size.height * 0.7f),
      style = Stroke(width = w * 0.16f),
    )
    drawRoundRect(OnWallpaper, Offset(0f, size.height * 0.42f), Size(w, size.height * 0.58f), CornerRadius(w * 0.18f))
  }
}

@Composable
private fun FingerprintGlyph(s: PhoneScale, modifier: Modifier) {
  Canvas(modifier.size(s.dp(44f))) {
    val stroke = Stroke(width = size.width * 0.05f)
    for (i in 1..4) {
      val r = size.width * 0.12f * i
      drawArc(
        OnWallpaper.copy(alpha = 0.8f),
        200f,
        140f,
        false,
        Offset(center.x - r, center.y - r * 0.9f),
        Size(r * 2, r * 2),
        style = stroke,
      )
    }
  }
}

@Composable
private fun LockShortcut(s: PhoneScale, glyph: Glyph) {
  Box(
    Modifier.size(s.dp(52f)).background(Color.Black.copy(alpha = 0.28f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(Modifier.size(s.dp(34f))) { drawGlyph(glyph, OnWallpaper) }
  }
}

// ---- Shared

@Composable
private fun StatusBar(s: PhoneScale, time: String?) {
  Row(
    Modifier.fillMaxWidth().height(s.dp(34f)).padding(horizontal = s.dp(24f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (time != null) Text(time, style = s.text(14f, FontWeight.Medium))
    Spacer(Modifier.weight(1f))
    Canvas(Modifier.size(width = s.dp(58f), height = s.dp(14f))) {
      val h = size.height
      val c = OnWallpaper
      // Signal bars
      for (i in 0 until 4) {
        val barH = h * (0.4f + 0.2f * i)
        drawRoundRect(c, Offset(i * h * 0.32f, h - barH), Size(h * 0.2f, barH), CornerRadius(h * 0.08f))
      }
      // Wi-Fi wedge
      drawArc(c, 225f, 90f, true, Offset(h * 1.55f, h * 0.05f), Size(h * 1.3f, h * 1.3f))
      // Battery
      val bx = h * 3.15f
      drawRoundRect(c, Offset(bx, h * 0.18f), Size(h * 0.95f, h * 0.64f), CornerRadius(h * 0.16f), style = Stroke(h * 0.1f))
      drawRoundRect(c, Offset(bx + h * 0.14f, h * 0.32f), Size(h * 0.55f, h * 0.36f), CornerRadius(h * 0.06f))
      drawRoundRect(c, Offset(bx + h * 0.98f, h * 0.38f), Size(h * 0.1f, h * 0.24f), CornerRadius(h * 0.04f))
    }
  }
}

@Composable
private fun NavHandle(s: PhoneScale, modifier: Modifier) {
  Box(modifier.size(width = s.dp(120f), height = s.dp(4f)).background(OnWallpaper.copy(alpha = 0.85f), RoundedCornerShape(50)))
}
