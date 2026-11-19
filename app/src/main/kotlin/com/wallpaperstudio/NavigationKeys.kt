package com.wallpaperstudio

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey

@Serializable data class Editor(val projectId: String) : NavKey
