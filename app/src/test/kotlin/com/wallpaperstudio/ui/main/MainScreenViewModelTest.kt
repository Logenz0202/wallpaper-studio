package com.wallpaperstudio.ui.main

import com.wallpaperstudio.core.model.CanvasSpec
import com.wallpaperstudio.data.InMemoryPresetRepository
import com.wallpaperstudio.data.InMemoryProjectRepository
import com.wallpaperstudio.domain.grid.GridLayout
import com.wallpaperstudio.domain.templates.LayoutTemplates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {
  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() = Dispatchers.resetMain()

  @Test
  fun openingABuiltIn_alwaysStartsFromTheUntouchedTemplate() = runTest {
    val projects = InMemoryProjectRepository()
    val viewModel = MainScreenViewModel(projects, InMemoryPresetRepository(), CanvasSpec())
    val cascade = viewModel.builtIns.single { it.name == "Cascade" }

    var first = ""
    viewModel.open(cascade) { first = it }
    projects.updateProject(first) { it.copy(title = "edited") }
    var second = ""
    viewModel.open(cascade) { second = it }

    assertNotEquals(first, second)
    assertEquals(GridLayout.sanitize(LayoutTemplates.cascade), projects.getProject(second).first()!!.grid)
    assertEquals("Cascade", projects.getProject(second).first()!!.title)
  }

  @Test
  fun cascadeIsTheLastBuiltIn() {
    val viewModel = MainScreenViewModel(InMemoryProjectRepository(), InMemoryPresetRepository(), CanvasSpec())
    assertEquals(listOf("Halves", "Grid", "Feature", "Side", "Cascade"), viewModel.builtIns.map { it.name })
  }

  @Test
  fun openingACustomLayout_linksTheProjectToIt() = runTest {
    val projects = InMemoryProjectRepository()
    val presets = InMemoryPresetRepository()
    val saved = presets.save("Mine", LayoutTemplates.feature)
    val viewModel = MainScreenViewModel(projects, presets, CanvasSpec())
    val custom = (viewModel.uiState.first { it is MainScreenUiState.Success } as MainScreenUiState.Success).customLayouts.single()

    var id = ""
    viewModel.open(custom) { id = it }

    assertEquals(saved.id, projects.getProject(id).first()!!.sourcePresetId)
  }
}
