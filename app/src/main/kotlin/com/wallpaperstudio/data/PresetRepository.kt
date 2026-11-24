package com.wallpaperstudio.data

import com.wallpaperstudio.core.model.GridPreset
import com.wallpaperstudio.core.model.GridSpec
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** User-saved layouts. Presets hold layout only, never photos. */
interface PresetRepository {
  val presets: Flow<List<GridPreset>>

  suspend fun save(name: String, grid: GridSpec): GridPreset

  /** Replace the layout of an existing preset (keeps its name). */
  suspend fun update(id: String, grid: GridSpec)

  suspend fun delete(id: String)
}

/** Stores presets as a small JSON file in app-private storage. */
class FilePresetRepository(private val file: File) : PresetRepository {
  private val json = Json { ignoreUnknownKeys = true }
  private val state = MutableStateFlow<List<GridPreset>?>(null)
  private val mutex = Mutex()

  override val presets: Flow<List<GridPreset>> = state.filterNotNull().onStart { ensureLoaded() }

  override suspend fun save(name: String, grid: GridSpec): GridPreset {
    val preset = GridPreset(id = UUID.randomUUID().toString(), name = name.trim(), grid = grid)
    edit { it + preset }
    return preset
  }

  override suspend fun update(id: String, grid: GridSpec) = edit { list ->
    list.map { if (it.id == id) it.copy(grid = grid) else it }
  }

  override suspend fun delete(id: String) = edit { list -> list.filterNot { it.id == id } }

  private suspend fun edit(transform: (List<GridPreset>) -> List<GridPreset>) {
    ensureLoaded()
    mutex.withLock {
      val next = transform(state.value.orEmpty())
      withContext(Dispatchers.IO) { write(next) }
      state.value = next
    }
  }

  private suspend fun ensureLoaded() {
    if (state.value != null) return
    mutex.withLock { if (state.value == null) state.value = withContext(Dispatchers.IO) { read() } }
  }

  private fun read(): List<GridPreset> =
    try {
      if (file.exists()) json.decodeFromString<List<GridPreset>>(file.readText()) else emptyList()
    } catch (e: Exception) {
      // Unreadable file: start fresh rather than crash, but keep a copy first, since the next
      // save would otherwise overwrite the user's layouts for good.
      runCatching { file.copyTo(File(file.parentFile, "${file.name}.unreadable-${System.currentTimeMillis()}")) }
      emptyList()
    }

  private fun write(presets: List<GridPreset>) {
    val tmp = File(file.parentFile, "${file.name}.tmp")
    tmp.writeText(json.encodeToString(presets))
    if (!tmp.renameTo(file)) {
      file.delete()
      tmp.renameTo(file)
    }
  }
}

/** Non-persistent version for tests and previews. */
class InMemoryPresetRepository : PresetRepository {
  private val state = MutableStateFlow<List<GridPreset>>(emptyList())
  override val presets: Flow<List<GridPreset>> = state

  override suspend fun save(name: String, grid: GridSpec): GridPreset =
    GridPreset(UUID.randomUUID().toString(), name.trim(), grid).also { state.value += it }

  override suspend fun update(id: String, grid: GridSpec) {
    state.value = state.value.map { if (it.id == id) it.copy(grid = grid) else it }
  }

  override suspend fun delete(id: String) {
    state.value = state.value.filterNot { it.id == id }
  }
}
