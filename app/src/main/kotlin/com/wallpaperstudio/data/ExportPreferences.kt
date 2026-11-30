package com.wallpaperstudio.data

import android.content.SharedPreferences

/** Export choices worth remembering between wallpapers. */
class ExportPreferences(private val prefs: SharedPreferences) {

  /**
   * Shrink the export to undo the home screen's wallpaper zoom. On by default: phones that report
   * a zoom almost always apply it, and the switch is only offered on those.
   */
  var matchHomeZoom: Boolean
    get() = prefs.getBoolean(KEY_MATCH_HOME_ZOOM, true)
    set(value) = prefs.edit().putBoolean(KEY_MATCH_HOME_ZOOM, value).apply()

  private companion object {
    const val KEY_MATCH_HOME_ZOOM = "match_home_zoom"
  }
}
