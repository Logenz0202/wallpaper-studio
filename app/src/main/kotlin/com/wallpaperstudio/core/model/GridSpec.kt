package com.wallpaperstudio.core.model

import kotlinx.serialization.Serializable

/**
 * A user-defined layout: a rows × columns grid whose columns (or rows) can be shifted, and whose
 * cells can be merged into larger ones.
 *
 * Grid "lines" are the things that get offset: columns when [offsetAxis] is [OffsetAxis.COLUMNS]
 * (or [OffsetAxis.NONE]), rows when it is [OffsetAxis.ROWS]. A shifted line holds one cell fewer
 * than a full line, so shifting never pushes a photo off the canvas: the shift becomes a margin at
 * one end of that line instead.
 */
@Serializable
data class GridSpec(
  val rows: Int = 3,
  val columns: Int = 3,
  /** Space between cells and at the left/right canvas edges, as a fraction of canvas width. */
  val gap: Float = 0.03f,
  /** Empty space above the grid, as a fraction of canvas height. */
  val marginTop: Float = 0.08f,
  /** Empty space below the grid, as a fraction of canvas height. */
  val marginBottom: Float = 0.08f,
  val offsetAxis: OffsetAxis = OffsetAxis.NONE,
  val offsetPattern: OffsetPattern = OffsetPattern.ALTERNATE,
  /** Shift strength for [OffsetPattern.ALTERNATE] and [OffsetPattern.CASCADE], 0..1 of a cell step. */
  val offsetAmount: Float = 0.5f,
  /**
   * Work the pattern from the other side: [OffsetPattern.ALTERNATE] shifts the 1st, 3rd… lines
   * instead of the 2nd, 4th…; [OffsetPattern.CASCADE] steps the other way (first line shifted most).
   */
  val offsetReversed: Boolean = false,
  /** Per-line shifts for [OffsetPattern.CUSTOM]: null = full line, 0..1 = shifted (one cell fewer). */
  val customOffsets: List<Float?> = emptyList(),
  val merges: List<MergeRegion> = emptyList(),
  /** Frame corner radius as a fraction of canvas width. */
  val cornerRadius: Float = 0.045f,
)

@Serializable
enum class OffsetAxis {
  NONE,
  COLUMNS,
  ROWS,
}

@Serializable
enum class OffsetPattern {
  /** Every other line is shifted by the same amount. */
  ALTERNATE,
  /** Each line is shifted a little more than the previous one, stepping diagonally. */
  CASCADE,
  /** Each line has its own shift. */
  CUSTOM,
}

/**
 * Grid cells merged into one frame: lines [lineStart]..[lineEnd], and cells [indexStart]..[indexEnd]
 * as counted in line [lineStart]. Other lines may be shifted by whole cells relative to it; their
 * cells are matched by position, so a merge is valid wherever the borders physically line up.
 */
@Serializable
data class MergeRegion(
  val lineStart: Int,
  val lineEnd: Int,
  val indexStart: Int,
  val indexEnd: Int,
)

/** A layout saved by the user for reuse. */
@Serializable
data class GridPreset(val id: String, val name: String, val grid: GridSpec)
