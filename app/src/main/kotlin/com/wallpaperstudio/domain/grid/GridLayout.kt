package com.wallpaperstudio.domain.grid

import com.wallpaperstudio.core.model.Frame
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.MergeRegion
import com.wallpaperstudio.core.model.NormalizedRect
import com.wallpaperstudio.core.model.OffsetAxis
import com.wallpaperstudio.core.model.OffsetPattern
import com.wallpaperstudio.core.model.Project
import kotlin.math.abs

/**
 * Turns a [GridSpec] into frames and implements the grid editing rules.
 *
 * Coordinates: a grid has "lines" (columns, or rows when offsetting rows) and each line holds
 * cells at an "index" along it. A shifted line holds one cell fewer, and its shift (0..1 of a
 * cell step) decides how the freed-up space splits between its two ends.
 */
object GridLayout {
  const val MAX_CELLS_PER_SIDE = 6

  /** Most photos a layout can hold (rows × columns before shifts and merges reduce it). */
  const val MAX_CELLS = 12

  fun canAddRow(grid: GridSpec) = grid.rows < MAX_CELLS_PER_SIDE && (grid.rows + 1) * grid.columns <= MAX_CELLS

  fun canAddColumn(grid: GridSpec) =
    grid.columns < MAX_CELLS_PER_SIDE && grid.rows * (grid.columns + 1) <= MAX_CELLS

  private val GridSpec.linesAreRows get() = offsetAxis == OffsetAxis.ROWS

  fun lineCount(grid: GridSpec) = if (grid.linesAreRows) grid.rows else grid.columns

  /** Cells in a line that isn't shifted. */
  fun fullLineLength(grid: GridSpec) = if (grid.linesAreRows) grid.columns else grid.rows

  /** Shifting needs at least two cells per line, since a shifted line drops one. */
  fun canOffset(grid: GridSpec) = grid.offsetAxis != OffsetAxis.NONE && fullLineLength(grid) >= 2

  /** Effective shift of every line: null = full line, 0..1 = shifted by that much of a cell step. */
  fun lineOffsets(grid: GridSpec): List<Float?> {
    val n = lineCount(grid)
    if (!canOffset(grid)) return List(n) { null }
    val amount = grid.offsetAmount.coerceIn(0f, 1f)
    return when (grid.offsetPattern) {
      OffsetPattern.ALTERNATE -> {
        val shifted = if (grid.offsetReversed) 0 else 1
        List(n) { if (it % 2 == shifted) amount else null }
      }
      OffsetPattern.CASCADE -> {
        List(n) { i ->
          val step = if (grid.offsetReversed) n - 1 - i else i
          if (n == 1) 0f else amount * step / (n - 1)
        }
      }
      OffsetPattern.CUSTOM -> List(n) { grid.customOffsets.getOrNull(it)?.coerceIn(0f, 1f) }
    }
  }

  private fun cellCount(grid: GridSpec, offsets: List<Float?>, line: Int) =
    fullLineLength(grid) - if (offsets[line] != null) 1 else 0

  // ---- Frame ids: based on the cell's row/column so they survive axis changes where possible.

  fun frameId(grid: GridSpec, line: Int, index: Int): String =
    if (grid.linesAreRows) "cell_${line}_$index" else "cell_${index}_$line"

  private fun parseId(grid: GridSpec, id: String): Pair<Int, Int>? {
    val parts = id.removePrefix("cell_").split('_')
    if (parts.size != 2 || !id.startsWith("cell_")) return null
    val row = parts[0].toIntOrNull() ?: return null
    val col = parts[1].toIntOrNull() ?: return null
    return if (grid.linesAreRows) row to col else col to row // (line, index)
  }

  // ---- Geometry

  fun buildFrames(grid: GridSpec, aspectRatio: Float): List<Frame> {
    val offsets = lineOffsets(grid)
    val spans = grid.merges.map { it to span(it, offsets) }
    val frames = mutableListOf<Frame>()
    for (line in 0 until lineCount(grid)) {
      for (index in 0 until cellCount(grid, offsets, line)) {
        val cell = cellSpan(line, index, offsets)
        val merge = spans.firstOrNull { (_, s) -> s.contains(cell) }
        val bounds =
          when {
            merge == null -> cellRect(grid, aspectRatio, offsets, line, index)
            merge.first.lineStart == line && merge.first.indexStart == index -> {
              val (region, s) = merge
              union(
                cellRect(grid, aspectRatio, offsets, region.lineStart, region.indexStart),
                cellRect(grid, aspectRatio, offsets, region.lineEnd, s.lastIndexIn(region.lineEnd, offsets)),
              )
            }
            else -> null // covered by a merged frame emitted earlier
          }
        if (bounds != null) {
          frames += Frame(id = frameId(grid, line, index), bounds = bounds, cornerRadiusNormalized = grid.cornerRadius)
        }
      }
    }
    return frames
  }

  private fun cellRect(grid: GridSpec, aspect: Float, offsets: List<Float?>, line: Int, index: Int): NormalizedRect {
    val gx = grid.gap
    val gy = grid.gap * aspect // same physical gap vertically
    val left = gx
    val right = 1f - gx
    val top = grid.marginTop
    val bottom = 1f - grid.marginBottom
    val lines = lineCount(grid)
    val along = fullLineLength(grid)
    val shift = offsets[line] ?: 0f

    return if (grid.linesAreRows) {
      val lineH = (bottom - top - gy * (lines - 1)) / lines
      val y0 = top + line * (lineH + gy)
      val step = (right - left + gx) / along
      val x0 = left + (shift + index) * step
      NormalizedRect(x0, y0, x0 + step - gx, y0 + lineH)
    } else {
      val lineW = (right - left - gx * (lines - 1)) / lines
      val x0 = left + line * (lineW + gx)
      val step = (bottom - top + gy) / along
      val y0 = top + (shift + index) * step
      NormalizedRect(x0, y0, x0 + lineW, y0 + step - gy)
    }
  }

  private fun union(a: NormalizedRect, b: NormalizedRect) =
    NormalizedRect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))

  // ---- Merging
  //
  // Cells are compared by *position* along their line (shift + index, in cell steps), so cells in
  // differently-configured lines still merge whenever their borders physically line up.

  private const val EPS = 1e-3f

  /** Lines [lineStart]..[lineEnd], positions [start, end) in cell steps. */
  private data class Span(val lineStart: Int, val lineEnd: Int, val start: Float, val end: Float) {
    val area get() = (lineEnd - lineStart + 1) * (end - start)

    fun contains(o: Span) =
      o.lineStart >= lineStart && o.lineEnd <= lineEnd && o.start >= start - EPS && o.end <= end + EPS

    fun intersects(o: Span) =
      lineStart <= o.lineEnd && o.lineStart <= lineEnd && start < o.end - EPS && o.start < end - EPS

    /** Index of this span's last cell within [line]. */
    fun lastIndexIn(line: Int, offsets: List<Float?>) = Math.round(end - (offsets[line] ?: 0f)) - 1
  }

  private fun cellSpan(line: Int, index: Int, offsets: List<Float?>): Span {
    val p = (offsets[line] ?: 0f) + index
    return Span(line, line, p, p + 1)
  }

  private fun span(r: MergeRegion, offsets: List<Float?>): Span {
    val shift = offsets.getOrNull(r.lineStart) ?: 0f
    return Span(r.lineStart, r.lineEnd, shift + r.indexStart, shift + r.indexEnd + 1)
  }

  private fun regionOf(s: Span, offsets: List<Float?>): MergeRegion {
    val shift = offsets[s.lineStart] ?: 0f
    return MergeRegion(s.lineStart, s.lineEnd, Math.round(s.start - shift), Math.round(s.end - shift) - 1)
  }

  private fun isWhole(x: Float) = abs(x - Math.round(x)) < EPS

  /** Every line of the span must have whole cells exactly covering [start, end). */
  private fun isValidSpan(grid: GridSpec, offsets: List<Float?>, s: Span): Boolean {
    if (s.lineStart < 0 || s.lineEnd >= lineCount(grid) || s.lineStart > s.lineEnd || s.end <= s.start) return false
    return (s.lineStart..s.lineEnd).all { line ->
      val first = s.start - (offsets[line] ?: 0f)
      val last = s.end - (offsets[line] ?: 0f) - 1
      isWhole(first) && isWhole(last) && Math.round(first) >= 0 && Math.round(last) < cellCount(grid, offsets, line)
    }
  }

  private fun cellOf(grid: GridSpec, frameId: String): Pair<Int, Int>? {
    val (line, index) = parseId(grid, frameId) ?: return null
    return if (line in 0 until lineCount(grid)) line to index else null
  }

  /** Cells a frame covers: its merge region, or the single cell. */
  fun regionOf(grid: GridSpec, frameId: String): MergeRegion? {
    val (line, index) = cellOf(grid, frameId) ?: return null
    val offsets = lineOffsets(grid)
    val cell = cellSpan(line, index, offsets)
    return grid.merges.firstOrNull { span(it, offsets).contains(cell) } ?: MergeRegion(line, line, index, index)
  }

  /** The region the selected frames would merge into, or null if they don't form a clean rectangle. */
  fun mergeCandidate(grid: GridSpec, selectedFrameIds: Set<String>): MergeRegion? {
    val offsets = lineOffsets(grid)
    val spans = selectedFrameIds.mapNotNull { regionOf(grid, it) }.distinct().map { span(it, offsets) }
    if (spans.size < 2) return null
    val box =
      Span(spans.minOf { it.lineStart }, spans.maxOf { it.lineEnd }, spans.minOf { it.start }, spans.maxOf { it.end })
    if (abs(spans.sumOf { it.area.toDouble() } - box.area) > EPS) return null // holes in the selection
    if (!isValidSpan(grid, offsets, box)) return null
    if (grid.merges.any { m -> span(m, offsets).let { it.intersects(box) && !box.contains(it) } }) return null
    return regionOf(box, offsets)
  }

  fun merge(grid: GridSpec, region: MergeRegion): GridSpec {
    val offsets = lineOffsets(grid)
    val box = span(region, offsets)
    return grid.copy(merges = grid.merges.filterNot { box.contains(span(it, offsets)) } + region)
  }

  fun split(grid: GridSpec, frameId: String): GridSpec {
    val (line, index) = cellOf(grid, frameId) ?: return grid
    val offsets = lineOffsets(grid)
    val cell = cellSpan(line, index, offsets)
    return grid.copy(merges = grid.merges.filterNot { span(it, offsets).contains(cell) })
  }

  // ---- Line offsets

  /** The lines (columns, or rows when shifting rows) a frame sits in. */
  fun linesOf(grid: GridSpec, frameId: String): IntRange? =
    regionOf(grid, frameId)?.let { it.lineStart..it.lineEnd }

  /** Frames that sit in any of [lines], e.g. to highlight selected columns. */
  fun framesInLines(grid: GridSpec, frameIds: Collection<String>, lines: Set<Int>): Set<String> =
    frameIds.filterTo(HashSet()) { id -> linesOf(grid, id)?.any { it in lines } == true }

  /** Set the same shift on several lines (null = not shifted); switches to CUSTOM. */
  fun withLinesOffset(grid: GridSpec, lines: Set<Int>, offset: Float?): GridSpec =
    lines.fold(withPattern(grid, OffsetPattern.CUSTOM)) { g, line -> withLineOffset(g, line, offset) }

  /** Switch pattern; entering CUSTOM starts from whatever the current pattern produces. */
  fun withPattern(grid: GridSpec, pattern: OffsetPattern): GridSpec =
    if (pattern == OffsetPattern.CUSTOM && grid.offsetPattern != OffsetPattern.CUSTOM) {
      grid.copy(offsetPattern = pattern, customOffsets = lineOffsets(grid))
    } else {
      grid.copy(offsetPattern = pattern)
    }

  /** Set one line's shift (null = full line); switches the grid to CUSTOM offsets. */
  fun withLineOffset(grid: GridSpec, line: Int, offset: Float?): GridSpec {
    val base = withPattern(grid, OffsetPattern.CUSTOM)
    val offsets = lineOffsets(base).toMutableList()
    if (line !in offsets.indices) return base
    offsets[line] = offset?.coerceIn(0f, 1f)
    return base.copy(customOffsets = offsets)
  }

  /** Change which lines get offset; merges are transposed so the same cells stay merged. */
  fun withAxis(grid: GridSpec, axis: OffsetAxis): GridSpec {
    val transpose = (grid.offsetAxis == OffsetAxis.ROWS) != (axis == OffsetAxis.ROWS)
    val merges =
      if (!transpose) grid.merges
      else grid.merges.map { MergeRegion(it.indexStart, it.indexEnd, it.lineStart, it.lineEnd) }
    return grid.copy(offsetAxis = axis, merges = merges, customOffsets = emptyList())
  }

  // ---- Consistency

  /** Clamp values and drop merges that no longer fit (e.g. after changing rows or shifts). */
  fun sanitize(grid: GridSpec): GridSpec {
    val columns = grid.columns.coerceIn(1, MAX_CELLS_PER_SIDE)
    var g =
      grid.copy(
        rows = grid.rows.coerceIn(1, minOf(MAX_CELLS_PER_SIDE, MAX_CELLS / columns)),
        columns = columns,
        gap = grid.gap.coerceIn(0f, 0.1f),
        marginTop = grid.marginTop.coerceIn(0f, 0.4f),
        marginBottom = grid.marginBottom.coerceIn(0f, 0.4f),
        offsetAmount = grid.offsetAmount.coerceIn(0f, 1f),
      )
    val lines = lineCount(g)
    g = g.copy(customOffsets = List(lines) { g.customOffsets.getOrNull(it) })
    val offsets = lineOffsets(g)
    val kept = mutableListOf<MergeRegion>()
    for (m in g.merges) {
      if (m.lineStart !in 0 until lines) continue
      val single = m.lineStart == m.lineEnd && m.indexStart == m.indexEnd
      val s = span(m, offsets)
      if (!single && isValidSpan(g, offsets, s) && kept.none { span(it, offsets).intersects(s) }) kept += m
    }
    return g.copy(merges = kept)
  }
}

/** Apply a grid to a project: regenerate frames and keep photos whose frame still exists. */
fun Project.withGrid(grid: GridSpec): Project {
  val clean = GridLayout.sanitize(grid)
  val frames = GridLayout.buildFrames(clean, canvasSpec.aspectRatio)
  val ids = frames.mapTo(HashSet()) { it.id }
  return copy(
    updatedAt = System.currentTimeMillis(),
    grid = clean,
    frames = frames,
    photos = photos.filterKeys { it in ids },
  )
}
