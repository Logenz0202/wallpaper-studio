package com.wallpaperstudio.domain.templates

import com.wallpaperstudio.core.model.CanvasSpec
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.MergeRegion
import com.wallpaperstudio.core.model.OffsetAxis
import com.wallpaperstudio.core.model.OffsetPattern
import com.wallpaperstudio.core.model.Project
import com.wallpaperstudio.domain.grid.withGrid
import java.util.UUID

/** Built-in starting layouts. Every one is an ordinary editable grid. */
object LayoutTemplates {

  /** Columns stepping diagonally down the screen, each one photo shorter than the grid. */
  val cascade =
    GridSpec(
      rows = 3,
      columns = 3,
      marginTop = 0.20f,
      marginBottom = 0.18f,
      offsetAxis = OffsetAxis.COLUMNS,
      offsetPattern = OffsetPattern.CASCADE,
      offsetAmount = 1f,
    )

  // Collage-style layouts: fill the screen edge to edge with thin, even gaps.
  private const val COLLAGE_GAP = 0.02f
  private const val COLLAGE_EDGE = 0.01f // top/bottom margin ≈ the side gap on a tall phone
  private val collage = GridSpec(gap = COLLAGE_GAP, marginTop = COLLAGE_EDGE, marginBottom = COLLAGE_EDGE, cornerRadius = 0.03f)

  /** Top and bottom halves. */
  val halves = collage.copy(rows = 2, columns = 1)

  /** Two by two. */
  val grid = collage.copy(rows = 2, columns = 2)

  /** One large photo on top, two below. */
  val feature = collage.copy(rows = 3, columns = 2, merges = listOf(MergeRegion(0, 1, 0, 1)))

  /** One tall photo on the left, two stacked on the right. */
  val side = collage.copy(rows = 2, columns = 2, merges = listOf(MergeRegion(0, 0, 0, 1)))

  val builtIns: List<Pair<String, GridSpec>> =
    listOf("Halves" to halves, "Grid" to grid, "Feature" to feature, "Side" to side, "Cascade" to cascade)

  fun createProject(title: String, grid: GridSpec, canvas: CanvasSpec = CanvasSpec()): Project =
    Project(id = UUID.randomUUID().toString(), title = title, canvasSpec = canvas).withGrid(grid)

  fun createBuiltIns(canvas: CanvasSpec = CanvasSpec()): List<Project> =
    builtIns.map { (title, grid) -> createProject(title, grid, canvas) }
}
