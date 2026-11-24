package com.wallpaperstudio.domain.grid

import com.wallpaperstudio.core.model.CanvasSpec
import com.wallpaperstudio.core.model.Frame
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.MergeRegion
import com.wallpaperstudio.core.model.OffsetAxis
import com.wallpaperstudio.core.model.OffsetPattern
import com.wallpaperstudio.core.model.PhotoTransform
import com.wallpaperstudio.core.model.Project
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GridLayoutTest {
  private val aspect = 1080f / 2400f
  private val eps = 1e-4f

  private fun frames(grid: GridSpec) = GridLayout.buildFrames(GridLayout.sanitize(grid), aspect)

  private fun assertInsideCanvas(frames: List<Frame>) =
    frames.forEach {
      val b = it.bounds
      assertTrue(
        "${it.id} out of canvas: $b",
        b.left >= -eps && b.top >= -eps && b.right <= 1 + eps && b.bottom <= 1 + eps,
      )
    }

  @Test
  fun plainGrid_hasRowsTimesColumnsCells_withEqualPhysicalGaps() {
    val f = frames(GridSpec(rows = 3, columns = 3, gap = 0.03f)).associateBy { it.id }
    assertEquals(9, f.size)
    val horizontalGapPx = (f.getValue("cell_0_1").bounds.left - f.getValue("cell_0_0").bounds.right) * 1080
    val verticalGapPx = (f.getValue("cell_1_0").bounds.top - f.getValue("cell_0_0").bounds.bottom) * 2400
    assertEquals(horizontalGapPx, verticalGapPx, 0.01f)
    assertEquals(0.03f * 1080, horizontalGapPx, 0.01f)
  }

  @Test
  fun cascade_everyColumnIsOneShorter_andStepsFromTopToBottom() {
    val grid =
      GridSpec(
        rows = 3,
        columns = 3,
        offsetAxis = OffsetAxis.COLUMNS,
        offsetPattern = OffsetPattern.CASCADE,
        offsetAmount = 1f,
      )
    val f = frames(grid)
    assertEquals(6, f.size) // 3 columns × 2 cells
    assertInsideCanvas(f)
    val byColumn = f.groupBy { it.bounds.left }.toSortedMap().values.toList()
    assertEquals(grid.marginTop, byColumn[0].minOf { it.bounds.top }, eps) // first column hugs the top
    assertEquals(1f - grid.marginBottom, byColumn[2].maxOf { it.bounds.bottom }, eps) // last hugs the bottom
    assertTrue(byColumn[1].minOf { it.bounds.top } > byColumn[0].minOf { it.bounds.top })
  }

  @Test
  fun alternate_shiftsEveryOtherColumn_withoutCropping() {
    val f = frames(GridSpec(rows = 4, columns = 3, offsetAxis = OffsetAxis.COLUMNS, offsetAmount = 1f))
    assertEquals(4 + 3 + 4, f.size)
    assertInsideCanvas(f)
  }

  @Test
  fun alternate_canShortenTheFirstLineInstead() {
    val base = GridSpec(rows = 3, columns = 3, offsetAxis = OffsetAxis.COLUMNS, offsetAmount = 0.5f)
    assertEquals(listOf(null, 0.5f, null), GridLayout.lineOffsets(base))
    assertEquals(listOf(0.5f, null, 0.5f), GridLayout.lineOffsets(base.copy(offsetReversed = true)))
    assertEquals(2 + 3 + 2, frames(base.copy(offsetReversed = true)).size)
  }

  @Test
  fun cascade_canStepTheOtherWay() {
    val base =
      GridSpec(rows = 3, columns = 3, offsetAxis = OffsetAxis.COLUMNS, offsetPattern = OffsetPattern.CASCADE, offsetAmount = 1f)
    assertEquals(listOf(0f, 0.5f, 1f), GridLayout.lineOffsets(base))
    assertEquals(listOf(1f, 0.5f, 0f), GridLayout.lineOffsets(base.copy(offsetReversed = true)))
    assertInsideCanvas(frames(base.copy(offsetReversed = true)))
  }

  @Test
  fun rowOffsets_dropOneCellPerShiftedRow() {
    val f = frames(GridSpec(rows = 3, columns = 4, offsetAxis = OffsetAxis.ROWS, offsetAmount = 0.5f))
    assertEquals(4 + 3 + 4, f.size)
    assertInsideCanvas(f)
  }

  @Test
  fun hero_mergedCellSpansItsRegion() {
    val f = frames(GridSpec(rows = 3, columns = 2, merges = listOf(MergeRegion(0, 1, 0, 1)))).associateBy { it.id }
    assertEquals(3, f.size)
    val hero = f.getValue("cell_0_0").bounds
    val plain = frames(GridSpec(rows = 3, columns = 2)).associateBy { it.id }
    assertEquals(plain.getValue("cell_1_1").bounds.bottom, hero.bottom, eps)
    assertEquals(plain.getValue("cell_1_1").bounds.right, hero.right, eps)
  }

  @Test
  fun mergeCandidate_acceptsRectangles_rejectsLShapes() {
    val grid = GridSpec(rows = 2, columns = 2)
    assertNotNull(GridLayout.mergeCandidate(grid, setOf("cell_0_0", "cell_0_1")))
    assertNotNull(GridLayout.mergeCandidate(grid, setOf("cell_0_0", "cell_0_1", "cell_1_0", "cell_1_1")))
    assertNull(GridLayout.mergeCandidate(grid, setOf("cell_0_0", "cell_0_1", "cell_1_0")))
    assertNull(GridLayout.mergeCandidate(grid, setOf("cell_0_0", "cell_1_1")))
  }

  @Test
  fun mergeCandidate_onlyJoinsColumnsWhoseBordersMatch() {
    val alternate = GridSpec(rows = 3, columns = 3, offsetAxis = OffsetAxis.COLUMNS, offsetAmount = 0.5f)
    // Columns 0 and 1 are shifted differently, so their cells don't line up.
    assertNull(GridLayout.mergeCandidate(alternate, setOf("cell_0_0", "cell_0_1")))
    // Cells within one column always line up.
    assertNotNull(GridLayout.mergeCandidate(alternate, setOf("cell_0_1", "cell_1_1")))
  }

  @Test
  fun mergeCandidate_matchesByPosition_notBySetting() {
    // Column 0 shifted by 0 (top-aligned, one cell fewer) lines up with full column 1.
    var grid = GridSpec(rows = 3, columns = 2, offsetAxis = OffsetAxis.COLUMNS, offsetPattern = OffsetPattern.CUSTOM)
    grid = GridLayout.withLineOffset(grid, 0, 0f)
    assertEquals(MergeRegion(0, 1, 0, 0), GridLayout.mergeCandidate(grid, setOf("cell_0_0", "cell_0_1")))

    // Shifted by a whole cell (bottom-aligned): its first cell lines up with column 1's second.
    grid = GridLayout.withLineOffset(grid, 0, 1f)
    val region = GridLayout.mergeCandidate(grid, setOf("cell_0_0", "cell_1_1"))
    assertNotNull(region)
    val merged = frames(GridLayout.merge(grid, region!!))
    assertEquals(4, merged.size) // 2 + 3 cells, two of them joined into one
    val plain = frames(grid).associateBy { it.id }
    val wide = merged.single { it.id == "cell_0_0" }.bounds
    assertEquals(plain.getValue("cell_0_0").bounds.top, wide.top, eps)
    assertEquals(plain.getValue("cell_1_1").bounds.right, wide.right, eps)
  }

  @Test
  fun aLayoutHoldsAtMostTwelvePhotos() {
    assertEquals(12, frames(GridSpec(rows = 6, columns = 6)).size)
    assertEquals(false, GridLayout.canAddRow(GridSpec(rows = 4, columns = 3)))
    assertEquals(false, GridLayout.canAddColumn(GridSpec(rows = 4, columns = 3)))
    assertEquals(true, GridLayout.canAddColumn(GridSpec(rows = 2, columns = 5)))
    assertEquals(false, GridLayout.canAddColumn(GridSpec(rows = 1, columns = 6))) // max 6 per side
  }

  @Test
  fun selectedColumnsShiftTogether() {
    val grid = GridSpec(rows = 3, columns = 3, offsetAxis = OffsetAxis.COLUMNS)
    val shifted = GridLayout.withLinesOffset(grid, setOf(0, 2), 0.3f)
    // Columns that weren't selected keep the shift they already had (column 2: "every other" 0.5).
    assertEquals(listOf(0.3f, 0.5f, 0.3f), GridLayout.lineOffsets(shifted))
    assertEquals(OffsetPattern.CUSTOM, shifted.offsetPattern)
  }

  @Test
  fun framesInLines_coversWholeColumns() {
    val grid = GridSpec(rows = 3, columns = 3)
    val ids = frames(grid).map { it.id }
    assertEquals(setOf("cell_0_1", "cell_1_1", "cell_2_1"), GridLayout.framesInLines(grid, ids, setOf(1)))
  }

  @Test
  fun builtIns_keepTheirJoinsAndFitOnScreen() {
    val expectedPhotos = mapOf("Halves" to 2, "Hero" to 3, "Star" to 7, "Mosaic" to 6, "Cascade" to 6)
    com.wallpaperstudio.domain.templates.LayoutTemplates.builtIns.forEach { (name, grid) ->
      assertEquals("$name joins", grid.merges.size, GridLayout.sanitize(grid).merges.size)
      val f = frames(grid)
      assertEquals("$name photos", expectedPhotos.getValue(name), f.size)
      assertInsideCanvas(f)
    }
  }

  @Test
  fun sanitize_dropsMergesThatNoLongerFit() {
    val grid = GridSpec(rows = 3, columns = 2, merges = listOf(MergeRegion(0, 1, 1, 2)))
    assertEquals(1, GridLayout.sanitize(grid).merges.size)
    assertEquals(0, GridLayout.sanitize(grid.copy(rows = 2)).merges.size)
  }

  @Test
  fun withAxis_keepsTheSameCellsMerged() {
    // Custom pattern with no shifted lines: switching axis alone must not move or unmerge anything.
    val hero =
      GridSpec(rows = 3, columns = 2, offsetPattern = OffsetPattern.CUSTOM, merges = listOf(MergeRegion(0, 1, 0, 1)))
    val asRows = GridLayout.withAxis(hero, OffsetAxis.ROWS)
    val before = frames(hero).associateBy { it.id }
    val after = frames(asRows).associateBy { it.id }
    assertEquals(before.keys, after.keys)
    before.forEach { (id, f) ->
      val o = after.getValue(id).bounds
      listOf(f.bounds.left to o.left, f.bounds.top to o.top, f.bounds.right to o.right, f.bounds.bottom to o.bottom)
        .forEach { (x, y) -> assertEquals(x, y, eps) }
    }
  }

  @Test
  fun shiftingLinesApart_unmergesCellsWhoseBordersNoLongerMatch() {
    val hero = GridSpec(rows = 3, columns = 2, merges = listOf(MergeRegion(0, 1, 0, 1)))
    val shifted = GridLayout.sanitize(GridLayout.withAxis(hero, OffsetAxis.COLUMNS)) // alternate by default
    assertTrue(shifted.merges.isEmpty())
  }

  @Test
  fun customLineOffset_shiftsOnlyThatLine() {
    val grid = GridLayout.withLineOffset(GridSpec(rows = 3, columns = 3, offsetAxis = OffsetAxis.COLUMNS), 1, 0.5f)
    assertEquals(listOf(null, 0.5f, null), GridLayout.lineOffsets(grid))
    assertEquals(8, frames(grid).size)
  }

  @Test
  fun withGrid_keepsPhotosInSurvivingCellsOnly() {
    val project =
      Project(id = "p", canvasSpec = CanvasSpec())
        .withGrid(GridSpec(rows = 3, columns = 1))
        .withPhoto("cell_0_0", PhotoTransform("content://a"))
        .withPhoto("cell_2_0", PhotoTransform("content://b"))
    val shrunk = project.withGrid(project.grid!!.copy(rows = 2))
    assertEquals(setOf("cell_0_0"), shrunk.photos.keys)
  }
}
