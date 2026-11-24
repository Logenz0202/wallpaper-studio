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

  /** Two photos, one above the other. */
  val halves = GridSpec(rows = 2, columns = 1, gap = 0.025f, marginTop = 0.02f, marginBottom = 0.02f, cornerRadius = 0.04f)

  /** One big photo on top, two below. */
  val hero = GridSpec(rows = 3, columns = 2, merges = listOf(MergeRegion(0, 1, 0, 1)))

  /**
   * Rows of 2, 3 and 2 photos: the outer rows are shifted half a photo, so six photos sit around
   * the one in the middle. 7 photos.
   */
  val star =
    GridSpec(
      rows = 3,
      columns = 3,
      gap = 0.03f,
      marginTop = 0.12f,
      marginBottom = 0.10f,
      cornerRadius = 0.05f,
      offsetAxis = OffsetAxis.ROWS,
      offsetPattern = OffsetPattern.ALTERNATE,
      offsetAmount = 0.5f,
      offsetReversed = true, // 1st and 3rd rows are the shorter ones
    )

  /** 2×2 photo top-left, two down the right, three along the bottom; edge to edge. 6 photos. */
  val mosaic =
    GridSpec(
      rows = 3,
      columns = 3,
      gap = 0.02f,
      marginTop = 0.01f,
      marginBottom = 0.01f,
      cornerRadius = 0.03f,
      merges = listOf(MergeRegion(0, 1, 0, 1)),
    )

  val builtIns: List<Pair<String, GridSpec>> =
    listOf("Halves" to halves, "Hero" to hero, "Star" to star, "Mosaic" to mosaic, "Cascade" to cascade)

  fun createProject(title: String, grid: GridSpec, canvas: CanvasSpec = CanvasSpec()): Project =
    Project(id = UUID.randomUUID().toString(), title = title, canvasSpec = canvas).withGrid(grid)

  fun createBuiltIns(canvas: CanvasSpec = CanvasSpec()): List<Project> =
    builtIns.map { (title, grid) -> createProject(title, grid, canvas) }
}
