package com.wallpaperstudio.core.export

import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperPassesTest {

  @Test
  fun home_undoesTheZoom() {
    assertEquals(listOf(WallpaperPass(home = true, lock = false, homeZoom = 1.1f)), wallpaperPasses(WallpaperTarget.HOME, 1.1f))
  }

  @Test
  fun lock_isNeverShrunk_becauseTheLockScreenDoesntZoom() {
    assertEquals(listOf(WallpaperPass(home = false, lock = true, homeZoom = 1f)), wallpaperPasses(WallpaperTarget.LOCK, 1.1f))
  }

  @Test
  fun both_withAZoom_givesEachScreenItsOwnImage() {
    assertEquals(
      listOf(
        WallpaperPass(home = true, lock = false, homeZoom = 1.1f),
        WallpaperPass(home = false, lock = true, homeZoom = 1f),
      ),
      wallpaperPasses(WallpaperTarget.BOTH, 1.1f),
    )
  }

  @Test
  fun both_withoutAZoom_sharesOneImage() {
    assertEquals(listOf(WallpaperPass(home = true, lock = true, homeZoom = 1f)), wallpaperPasses(WallpaperTarget.BOTH, 1f))
  }
}
