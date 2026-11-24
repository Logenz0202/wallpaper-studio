package com.wallpaperstudio.ui.editor

import com.wallpaperstudio.data.InMemoryPresetRepository
import com.wallpaperstudio.data.InMemoryProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {
  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() = Dispatchers.resetMain()

  @Test
  fun assignAndClearPhoto_keepsFrameGeometry() = runTest {
    val repo = InMemoryProjectRepository()
    val original = repo.projects.first().first()
    val frameId = original.frames.first().id
    val viewModel = EditorViewModel(original.id, repo, InMemoryPresetRepository())

    viewModel.assignPhoto(frameId, "content://media/photo/1")
    val withPhoto = repo.getProject(original.id).first()!!
    assertEquals("content://media/photo/1", withPhoto.photoForFrame(frameId)?.imageUri)
    assertEquals(original.frames, withPhoto.frames)

    viewModel.clearPhoto(frameId)
    val cleared = repo.getProject(original.id).first()!!
    assertNull(cleared.photoForFrame(frameId))
    assertEquals(original.frames, cleared.frames)
  }

  @Test
  fun updateGrid_regeneratesFrames() = runTest {
    val repo = InMemoryProjectRepository()
    val original = repo.projects.first().first()
    val viewModel = EditorViewModel(original.id, repo, InMemoryPresetRepository())

    viewModel.updateGrid { it.copy(rows = 4, columns = 4, offsetAxis = com.wallpaperstudio.core.model.OffsetAxis.NONE) }

    assertEquals(16, repo.getProject(original.id).first()!!.frames.size)
  }

  @Test
  fun saveAsPreset_storesTheCurrentLayout() = runTest {
    val repo = InMemoryProjectRepository()
    val presets = InMemoryPresetRepository()
    val original = repo.projects.first().first()
    val viewModel = EditorViewModel(original.id, repo, presets)
    viewModel.assignPhoto(original.frames.first().id, "content://media/photo/1")
    viewModel.updateGrid { it.copy(rows = 2) }
    viewModel.saveAsPreset("Mine")

    val saved = presets.presets.first().single()
    assertEquals("Mine", saved.name)
    assertEquals(2, saved.grid.rows)
  }
}
