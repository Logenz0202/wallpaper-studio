package com.wallpaperstudio.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BlackToTransparentTest {

  private fun alpha(c: Int) = (c ushr 24) and 0xFF

  private fun channel(c: Int, shift: Int) = (c shr shift) and 0xFF

  /** Draws [src] over an opaque black pixel, as the screenshot was taken. */
  private fun overBlack(src: Int): Int {
    val a = alpha(src)
    fun ch(shift: Int) = (channel(src, shift) * a + 127) / 255
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
  }

  @Test
  fun black_becomesFullyTransparent() {
    assertEquals(0, blackToTransparent(0xFF000000.toInt()))
  }

  @Test
  fun white_staysOpaqueWhite() {
    assertEquals(0xFFFFFFFF.toInt(), blackToTransparent(0xFFFFFFFF.toInt()))
  }

  @Test
  fun brightestChannel_setsTheOpacity() {
    val out = blackToTransparent(0xFF804020.toInt())
    assertEquals(0x80, alpha(out))
    assertEquals(0xFF, channel(out, 16)) // the brightest channel is fully saturated
  }

  @Test
  fun nearBlack_allowsCompressionNoise_butNotDarkColours() {
    assert(isNearBlack(0xFF000000.toInt()))
    assert(isNearBlack(0xFF0A0C08.toInt())) // JPEG noise around black
    assert(!isNearBlack(0xFF1E1B19.toInt())) // graphite
    assert(!isNearBlack(0xFF00000F.toInt())) // very dark navy
    assert(!isNearBlack(0xFF101010.toInt()))
  }

  @Test
  fun result_looksTheSameOverBlack() {
    for (color in listOf(0xFF804020, 0xFF3B8CF0, 0xFF101010, 0xFFE5486D, 0xFF7F7F7F)) {
      val original = color.toInt()
      val back = overBlack(blackToTransparent(original))
      for (shift in listOf(16, 8, 0)) {
        val diff = kotlin.math.abs(channel(back, shift) - channel(original, shift))
        assert(diff <= 1) { "channel $shift of ${Integer.toHexString(original)} off by $diff" }
      }
    }
  }
}
