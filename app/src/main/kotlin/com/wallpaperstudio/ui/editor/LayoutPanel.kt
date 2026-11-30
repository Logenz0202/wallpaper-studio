package com.wallpaperstudio.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.OffsetAxis
import com.wallpaperstudio.core.model.OffsetPattern
import com.wallpaperstudio.domain.grid.GridLayout
import com.wallpaperstudio.ui.theme.filledButtonBorder
import kotlin.math.roundToInt

/** The layout editor's sections. Each one decides what tapping a cell on the preview does. */
internal enum class LayoutTab(val label: String) {
  GRID("Grid"), // no selection
  STYLE("Style"), // no selection
  SHIFT("Shift"), // tap selects whole columns/rows (manual shifting)
  JOIN("Join"), // tap selects single cells
}

/**
 * Layout controls, one small section at a time. Selection happens on the preview; this panel acts
 * on it. Content height is fixed so the preview above never jumps while editing.
 */
@Composable
internal fun LayoutPanel(
  grid: GridSpec,
  canvasWidthPx: Int,
  tab: LayoutTab,
  onTabChange: (LayoutTab) -> Unit,
  joinSelection: Set<String>,
  shiftLines: Set<Int>,
  onGridChange: ((GridSpec) -> GridSpec) -> Unit,
  onClearSelection: () -> Unit,
  onSave: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Segmented(
        options = LayoutTab.entries.map { it to it.label },
        selected = tab,
        onSelect = onTabChange,
        modifier = Modifier.weight(1f),
      )
      Button(onClick = onSave, border = filledButtonBorder()) { Text("Save") }
    }

    Column(
      modifier = Modifier.fillMaxWidth().height(CONTENT_HEIGHT),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      when (tab) {
        LayoutTab.GRID -> GridSection(grid, onGridChange)
        LayoutTab.STYLE -> StyleSection(grid, canvasWidthPx, onGridChange)
        LayoutTab.SHIFT -> ShiftSection(grid, shiftLines, onGridChange)
        LayoutTab.JOIN -> JoinSection(grid, joinSelection, onGridChange, onClearSelection)
      }
    }
  }
}

private val CONTENT_HEIGHT = 224.dp

// ---- Grid: how many cells

@Composable
private fun GridSection(grid: GridSpec, onGridChange: ((GridSpec) -> GridSpec) -> Unit) {
  Stepper("Rows", grid.rows, canAdd = GridLayout.canAddRow(grid)) { v -> onGridChange { it.copy(rows = v) } }
  Stepper("Columns", grid.columns, canAdd = GridLayout.canAddColumn(grid)) { v ->
    onGridChange { it.copy(columns = v) }
  }
  val photos = GridLayout.buildFrames(grid, 0.5f).size
  Hint("$photos ${if (photos == 1) "photo" else "photos"} · up to ${GridLayout.MAX_CELLS}")
}

@Composable
private fun Stepper(label: String, value: Int, canAdd: Boolean, onChange: (Int) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    StepButton(plus = false, "Fewer ${label.lowercase()}", enabled = value > 1) { onChange(value - 1) }
    Text("$value", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
    StepButton(plus = true, "More ${label.lowercase()}", enabled = canAdd) { onChange(value + 1) }
  }
}

/** A bare, bold orange + or − with the standard 48 dp touch area. */
@Composable
private fun StepButton(plus: Boolean, description: String, enabled: Boolean, onClick: () -> Unit) {
  val color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
  IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.semantics { contentDescription = description }) {
    Canvas(Modifier.size(18.dp)) {
      val stroke = 3.dp.toPx()
      drawLine(color, Offset(0f, center.y), Offset(size.width, center.y), stroke, StrokeCap.Round)
      if (plus) drawLine(color, Offset(center.x, 0f), Offset(center.x, size.height), stroke, StrokeCap.Round)
    }
  }
}

// ---- Style: gaps, corners, space above and below

@Composable
private fun StyleSection(grid: GridSpec, canvasWidthPx: Int, onGridChange: ((GridSpec) -> GridSpec) -> Unit) {
  fun px(fraction: Float) = "${(fraction * canvasWidthPx).roundToInt()} px"
  LabeledSlider("Gaps", grid.gap, 0f..0.08f, px(grid.gap)) { v -> onGridChange { it.copy(gap = v) } }
  LabeledSlider("Corners", grid.cornerRadius, 0f..0.12f, px(grid.cornerRadius)) { v ->
    onGridChange { it.copy(cornerRadius = v) }
  }
  LabeledSlider("Top", grid.marginTop, 0f..0.4f, percent(grid.marginTop)) { v -> onGridChange { it.copy(marginTop = v) } }
  LabeledSlider("Bottom", grid.marginBottom, 0f..0.4f, percent(grid.marginBottom)) { v ->
    onGridChange { it.copy(marginBottom = v) }
  }
}

// ---- Shift: move columns (or rows) out of line; a shifted one holds one photo less

@Composable
private fun ShiftSection(grid: GridSpec, selectedLines: Set<Int>, onGridChange: ((GridSpec) -> GridSpec) -> Unit) {
  Segmented(
    options = listOf(OffsetAxis.NONE to "Off", OffsetAxis.COLUMNS to "Columns", OffsetAxis.ROWS to "Rows"),
    selected = grid.offsetAxis,
  ) { axis -> onGridChange { GridLayout.withAxis(it, axis) } }

  val rows = grid.offsetAxis == OffsetAxis.ROWS
  val line = if (rows) "row" else "column"
  if (grid.offsetAxis == OffsetAxis.NONE) {
    Hint("Move columns or rows out of line. A shifted one holds one photo less, so nothing gets cut off.")
    return
  }
  if (!GridLayout.canOffset(grid)) {
    Hint("Each $line needs at least 2 photos to shift. Add more in Grid.")
    return
  }

  Segmented(
    options =
      listOf(
        OffsetPattern.ALTERNATE to "Every other",
        OffsetPattern.CASCADE to "Staircase",
        OffsetPattern.CUSTOM to "Manual",
      ),
    selected = grid.offsetPattern,
  ) { pattern -> onGridChange { GridLayout.withPattern(it, pattern) } }

  if (grid.offsetPattern != OffsetPattern.CUSTOM) {
    LabeledSlider("Amount", grid.offsetAmount, 0f..1f, percent(grid.offsetAmount)) { v ->
      onGridChange { it.copy(offsetAmount = v) }
    }
    val sides =
      when {
        grid.offsetPattern == OffsetPattern.ALTERNATE -> listOf(true to "1st shorter", false to "2nd shorter")
        rows -> listOf(false to "Steps right", true to "Steps left")
        else -> listOf(false to "Steps down", true to "Steps up")
      }
    Segmented(options = sides, selected = grid.offsetReversed) { reversed ->
      onGridChange { it.copy(offsetReversed = reversed) }
    }
    return
  }

  // Manual: the selected columns move together.
  if (selectedLines.isEmpty()) {
    Hint("Tap ${line}s on the preview to select them, then shift them here.")
    return
  }
  val offsets = GridLayout.lineOffsets(grid)
  val shiftedValues = selectedLines.sorted().mapNotNull { offsets.getOrNull(it) }
  val count = selectedLines.size
  Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
      if (count == 1) "${line.replaceFirstChar { it.uppercase() }} ${selectedLines.single() + 1}" else "$count ${line}s",
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.weight(1f),
    )
    Text("Shifted", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.width(8.dp))
    Switch(
      checked = shiftedValues.isNotEmpty(),
      onCheckedChange = { on -> onGridChange { GridLayout.withLinesOffset(it, selectedLines, if (on) 0.5f else null) } },
      colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
    )
  }
  if (shiftedValues.isNotEmpty()) {
    val amount = shiftedValues.first()
    LabeledSlider("Amount", amount, 0f..1f, percent(amount)) { v ->
      onGridChange { GridLayout.withLinesOffset(it, selectedLines, v) }
    }
  }
}

// ---- Join: merge neighbouring cells whose edges line up

@Composable
private fun JoinSection(
  grid: GridSpec,
  selection: Set<String>,
  onGridChange: ((GridSpec) -> GridSpec) -> Unit,
  onClearSelection: () -> Unit,
) {
  val candidate = GridLayout.mergeCandidate(grid, selection)
  val joinedSelected =
    selection.filter { id ->
      GridLayout.regionOf(grid, id)?.let { it.lineStart != it.lineEnd || it.indexStart != it.indexEnd } == true
    }

  Hint(
    when {
      selection.isEmpty() -> "Tap neighbouring cells on the preview to join them into one bigger photo."
      candidate != null -> "Ready to join ${selection.size} cells."
      selection.size == 1 && joinedSelected.isNotEmpty() -> "This cell is joined. Split it, or select more to join."
      selection.size == 1 -> "Now tap the cells to join it with."
      else -> "These can't be joined: together they must make a rectangle with matching edges."
    }
  )
  Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Button(
      onClick = {
        candidate?.let { region -> onGridChange { GridLayout.merge(it, region) } }
        onClearSelection()
      },
      enabled = candidate != null,
      border = filledButtonBorder(candidate != null),
    ) {
      Text("Join")
    }
    if (joinedSelected.isNotEmpty()) {
      OutlinedButton(
        onClick = {
          onGridChange { g -> joinedSelected.fold(g) { acc, id -> GridLayout.split(acc, id) } }
          onClearSelection()
        }
      ) {
        Text("Split")
      }
    }
    if (selection.isNotEmpty()) {
      TextButton(onClick = onClearSelection) { Text("Clear") }
    }
  }
}

// ---- Building blocks

@Composable
private fun <T> Segmented(
  options: List<Pair<T, String>>,
  selected: T,
  modifier: Modifier = Modifier.fillMaxWidth(),
  onSelect: (T) -> Unit,
) {
  SingleChoiceSegmentedButtonRow(modifier = modifier) {
    options.forEachIndexed { i, (value, label) ->
      SegmentedButton(
        selected = value == selected,
        onClick = { onSelect(value) },
        shape = SegmentedButtonDefaults.itemShape(i, options.size),
        icon = {},
        colors =
          SegmentedButtonDefaults.colors(
            activeContainerColor = MaterialTheme.colorScheme.primary,
            activeContentColor = MaterialTheme.colorScheme.onPrimary,
            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            activeBorderColor = MaterialTheme.colorScheme.onPrimary,
            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
      ) {
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
      }
    }
  }
}

@Composable
private fun LabeledSlider(
  label: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  valueText: String,
  onChange: (Float) -> Unit,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(72.dp))
    Slider(
      value = value,
      onValueChange = onChange,
      valueRange = range,
      modifier = Modifier.weight(1f).height(32.dp),
      colors =
        SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.primary,
          activeTrackColor = MaterialTheme.colorScheme.primary,
          inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
        ),
    )
    Text(
      valueText,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(52.dp).padding(start = 8.dp),
    )
  }
}

@Composable
private fun Hint(text: String) {
  Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun percent(fraction: Float) = "${(fraction * 100).roundToInt()}%"
