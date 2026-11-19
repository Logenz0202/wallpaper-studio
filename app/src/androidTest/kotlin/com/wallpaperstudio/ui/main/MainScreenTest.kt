package com.wallpaperstudio.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.wallpaperstudio.domain.templates.LayoutTemplates
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.wallpaperstudio.ui.main.MainScreen]. */
class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Before
  fun setup() {
    composeTestRule.setContent { MainScreen(FAKE_PROJECTS) }
  }

  @Test
  fun projectTitles_areDisplayed() {
    FAKE_PROJECTS.forEach { composeTestRule.onNodeWithText(it.title).assertExists() }
  }
}

private val FAKE_PROJECTS =
  listOf(LayoutTemplates.createCascadingStaggered(), LayoutTemplates.createVerticalStrips())
