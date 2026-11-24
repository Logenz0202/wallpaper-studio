package com.wallpaperstudio.data

import com.wallpaperstudio.domain.templates.LayoutTemplates
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilePresetRepositoryTest {
  private val dir = createTempDirectory("presets").toFile()
  private val file = File(dir, "presets.json")

  @Test
  fun layoutsSurviveARestart() = runTest {
    FilePresetRepository(file).save("Mine", LayoutTemplates.mosaic)

    val reopened = FilePresetRepository(file).presets.first()

    assertEquals(listOf("Mine"), reopened.map { it.name })
    assertEquals(LayoutTemplates.mosaic, reopened.single().grid)
  }

  @Test
  fun anUnreadableFileIsBackedUpBeforeBeingReplaced() = runTest {
    file.writeText("{ not json")
    val repo = FilePresetRepository(file)

    assertTrue(repo.presets.first().isEmpty())
    repo.save("New", LayoutTemplates.halves)

    val backup = dir.listFiles()!!.single { it.name.startsWith("presets.json.unreadable-") }
    assertEquals("{ not json", backup.readText())
  }
}
