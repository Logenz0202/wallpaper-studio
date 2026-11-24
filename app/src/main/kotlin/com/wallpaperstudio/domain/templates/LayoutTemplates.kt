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

  /** Staggered bricks: two columns, every other one half a photo lower. 7 photos. */
  val brick =
    GridSpec(
      rows = 4,
      columns = 2,
      gap = 0.025f,
      marginTop = 0.04f,
      marginBottom = 0.04f,
      cornerRadius = 0.04f,
      offsetAxis = OffsetAxis.COLUMNS,
      offsetPattern = OffsetPattern.ALTERNATE,
      offsetAmount = 0.5f,
    )

  /** Two tall rounded cards stepping down, with room for the clock above. 2 photos. */
  val steps =
    GridSpec(
      rows = 3,
      columns = 2,
      gap = 0.04f,
      marginTop = 0.14f,
      marginBottom = 0.06f,
      cornerRadius = 0.07f,
      offsetAxis = OffsetAxis.COLUMNS,
      offsetPattern = OffsetPattern.CASCADE,
      offsetAmount = 1f,
      merges = listOf(MergeRegion(0, 0, 0, 1), MergeRegion(1, 1, 0, 1)),
    )

  /** Three tall strips, the middle one shorter and centred. 3 photos. */
  val trio =
    GridSpec(
      rows = 3,
      columns = 3,
      gap = 0.035f,
      marginTop = 0.12f,
      marginBottom = 0.08f,
      cornerRadius = 0.06f,
      offsetAxis = OffsetAxis.COLUMNS,
      offsetPattern = OffsetPattern.ALTERNATE,
      offsetAmount = 0.5f,
      merges = listOf(MergeRegion(0, 0, 0, 2), MergeRegion(1, 1, 0, 1), MergeRegion(2, 2, 0, 2)),
    )

  val builtIns: List<Pair<String, GridSpec>> =
    listOf("Mosaic" to mosaic, "Brick" to brick, "Steps" to steps, "Trio" to trio, "Cascade" to cascade)

  fun createProject(title: String, grid: GridSpec, canvas: CanvasSpec = CanvasSpec()): Project =
    Project(id = UUID.randomUUID().toString(), title = title, canvasSpec = canvas).withGrid(grid)

  fun createBuiltIns(canvas: CanvasSpec = CanvasSpec()): List<Project> =
    builtIns.map { (title, grid) -> createProject(title, grid, canvas) }
}
