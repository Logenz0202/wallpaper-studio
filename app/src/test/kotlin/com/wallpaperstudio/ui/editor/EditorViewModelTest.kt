package com.wallpaperstudio.ui.editor

import androidx.lifecycle.ViewModel
import com.wallpaperstudio.core.export.ExportOptions
import com.wallpaperstudio.core.export.WallpaperExporter
import com.wallpaperstudio.core.export.WallpaperSetter
import com.wallpaperstudio.core.export.WallpaperTarget
import com.wallpaperstudio.core.model.OffsetAxis
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.data.InMemoryPresetRepository
import com.wallpaperstudio.data.InMemoryProjectRepository
import com.wallpaperstudio.domain.templates.LayoutTemplates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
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

  private val repo = InMemoryProjectRepository()
  private val presets = InMemoryPresetRepository()

  private suspend fun TestScope.editorFor(
    project: Project = LayoutTemplates.createProject("Cascade", LayoutTemplates.cascade),
    exporter: WallpaperExporter = WallpaperExporter { _, _ -> error("not used") },
    setter: WallpaperSetter = WallpaperSetter { _, _, _ -> error("not used") },
  ): Pair<Project, EditorViewModel> {
    repo.saveProject(project)
    return project to EditorViewModel(project.id, repo, presets, exporter, CoroutineScope(Dispatchers.Main), setter)
  }

  @Test
  fun setWallpaper_passesTheTargetAndOptions_andReportsIt() = runTest {
    var applied: Pair<ExportOptions, WallpaperTarget>? = null
    val (_, viewModel) = editorFor(setter = { _, options, target -> applied = options to target })

    viewModel.setWallpaper(ExportOptions(background = 0xFF1B2A41, homeZoom = 1.1f), WallpaperTarget.BOTH)

    assertEquals(ExportOptions(0xFF1B2A41, 1.1f) to WallpaperTarget.BOTH, applied)
    assertEquals(ExportState.Applied(WallpaperTarget.BOTH), viewModel.exportState.value)
  }

  @Test
  fun setWallpaper_reportsFailures() = runTest {
    val (_, viewModel) = editorFor(setter = { _, _, _ -> error("not allowed") })

    viewModel.setWallpaper(ExportOptions(), WallpaperTarget.HOME)

    assertEquals(ExportState.Failed("not allowed"), viewModel.exportState.value)
  }

  @Test
  fun assignAndClearPhoto_keepsFrameGeometry() = runTest {
    val (original, viewModel) = editorFor()
    val frameId = original.frames.first().id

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
    val (original, viewModel) = editorFor()

    viewModel.updateGrid { it.copy(rows = 3, columns = 4, offsetAxis = OffsetAxis.NONE) }

    assertEquals(12, repo.getProject(original.id).first()!!.frames.size)
  }

  @Test
  fun photoFraming_canBeAdjustedAndReset_keepingThePhoto() = runTest {
    val (original, viewModel) = editorFor()
    val frameId = original.frames.first().id
    viewModel.assignPhoto(frameId, "content://media/photo/1")

    viewModel.setPhotoFraming(frameId, com.wallpaperstudio.core.model.PhotoTransform("ignored", scale = 2f, panOffsetX = 0.3f))
    val adjusted = repo.getProject(original.id).first()!!.photoForFrame(frameId)!!
    assertEquals("content://media/photo/1", adjusted.imageUri)
    assertEquals(2f, adjusted.scale)

    viewModel.resetPhotoFraming(frameId)
    assertEquals(1f, repo.getProject(original.id).first()!!.photoForFrame(frameId)!!.scale)
  }

  @Test
  fun saveAsNewLayout_storesLayoutOnly_andLinksTheProjectToIt() = runTest {
    val (original, viewModel) = editorFor()
    viewModel.assignPhoto(original.frames.first().id, "content://media/photo/1")
    viewModel.updateGrid { it.copy(rows = 2) }

    viewModel.saveAsNewLayout("Mine")

    val saved = presets.presets.first().single()
    assertEquals("Mine", saved.name)
    assertEquals(2, saved.grid.rows)
    assertEquals(saved.id, repo.getProject(original.id).first()!!.sourcePresetId)
  }

  @Test
  fun updateSourceLayout_overwritesTheCustomLayoutItCameFrom() = runTest {
    val custom = presets.save("Mine", LayoutTemplates.halves)
    val project = LayoutTemplates.createProject("Mine", custom.grid).copy(sourcePresetId = custom.id)
    val (_, viewModel) = editorFor(project)

    viewModel.updateGrid { it.copy(columns = 5) }
    viewModel.updateSourceLayout()

    assertEquals(5, presets.presets.first().single().grid.columns)
  }

  @Test
  fun export_reportsFailures_andCanBeDismissed() = runTest {
    val (_, viewModel) = editorFor(exporter = { _, _ -> error("disk full") })

    viewModel.export(ExportOptions())
    assertEquals(ExportState.Failed("disk full"), viewModel.exportState.value)

    viewModel.dismissExportResult()
    assertEquals(ExportState.Idle, viewModel.exportState.value)
  }

  @Test
  fun export_usesTheChosenBackground_withoutChangingTheProject() = runTest {
    var exportedOn: Long? = null
    val (original, viewModel) =
      editorFor(exporter = { _, options ->
        exportedOn = options.background
        android.net.Uri.EMPTY
      })

    viewModel.export(ExportOptions(background = 0xFF9CAF88))

    assertEquals(0xFF9CAF88, exportedOn)
    // Editing stays on black: the colour belongs to the export, not the project.
    assertEquals(original.canvasSpec, repo.getProject(original.id).first()!!.canvasSpec)
  }

  @Test
  fun unsavedLayoutChanges_areTracked_photosDontCount() = runTest {
    val (original, viewModel) = editorFor()
    assertEquals(false, viewModel.hasUnsavedLayoutChanges.value)

    viewModel.assignPhoto(original.frames.first().id, "content://media/photo/1")
    assertEquals(false, viewModel.hasUnsavedLayoutChanges.value)

    viewModel.updateGrid { it.copy(rows = 2) }
    assertEquals(true, viewModel.hasUnsavedLayoutChanges.value)

    viewModel.saveAsNewLayout("Mine")
    assertEquals(false, viewModel.hasUnsavedLayoutChanges.value)
  }

  @Test
  fun closingTheEditor_discardsTheWorkingCopy() = runTest {
    val (original, viewModel) = editorFor()
    val clear = ViewModel::class.java.getDeclaredMethod("onCleared").apply { isAccessible = true }

    clear.invoke(viewModel)

    assertNull(repo.getProject(original.id).first())
  }
}
