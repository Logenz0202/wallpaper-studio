package com.wallpaperstudio.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.wallpaperstudio.domain.templates.LayoutTemplates
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.wallpaperstudio.ui.main.MainScreen]. */
class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private val builtIns =
    LayoutTemplates.builtIns.map { (name, grid) -> LayoutPreview(name, grid, LayoutTemplates.createProject(name, grid)) }

  @Before
  fun setup() {
    composeTestRule.setContent { MainScreen(builtIns = builtIns, customLayouts = emptyList()) }
  }

  @Test
  fun builtInLayouts_areDisplayed() {
    composeTestRule.onNodeWithText("Cascade").assertExists()
  }

  @Test
  fun emptyCustomSection_explainsHowToAddLayouts() {
    composeTestRule.onNodeWithText("Custom layouts").assertExists()
  }
}
