package com.wallpaperstudio.ui.editor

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
    val viewModel = EditorViewModel(original.id, repo)

    viewModel.assignPhoto(frameId, "content://media/photo/1")
    val withPhoto = repo.getProject(original.id).first()!!
    assertEquals("content://media/photo/1", withPhoto.photoForFrame(frameId)?.imageUri)
    assertEquals(original.frames, withPhoto.frames)

    viewModel.clearPhoto(frameId)
    val cleared = repo.getProject(original.id).first()!!
    assertNull(cleared.photoForFrame(frameId))
    assertEquals(original.frames, cleared.frames)
  }
}
