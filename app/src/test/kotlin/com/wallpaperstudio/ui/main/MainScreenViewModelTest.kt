package com.wallpaperstudio.ui.main

import com.wallpaperstudio.core.model.CanvasSpec
import com.wallpaperstudio.data.InMemoryPresetRepository
import com.wallpaperstudio.data.InMemoryProjectRepository
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MainScreenViewModelTest {
  @Test
  fun uiState_initiallyLoading() = runTest {
    val viewModel = MainScreenViewModel(InMemoryProjectRepository(), InMemoryPresetRepository(), CanvasSpec())
    assertEquals(MainScreenUiState.Loading, viewModel.uiState.first())
  }
}
