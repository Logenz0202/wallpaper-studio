package com.wallpaperstudio.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.core.model.GridSpec
import com.wallpaperstudio.core.model.OffsetAxis
import com.wallpaperstudio.core.model.OffsetPattern
import com.wallpaperstudio.domain.grid.GridLayout
import com.wallpaperstudio.ui.theme.AppIcons
import kotlin.math.roundToInt

private enum class LayoutTab(val label: String) {
  GRID("Grid"),
  OFFSET("Offset"),
  MERGE("Merge"),
}

/**
 * Layout controls, split into three small tabs so only a few controls show at once.
 * Cell selection happens on the canvas; this panel acts on it.
 */
@Composable
internal fun LayoutPanel(
  grid: GridSpec,
  selection: Set<String>,
  onGridChange: ((GridSpec) -> GridSpec) -> Unit,
  onClearSelection: () -> Unit,
  onSavePreset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var tab by rememberSaveable { mutableStateOf(LayoutTab.GRID) }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      LayoutTab.entries.forEach { t ->
        TabLabel(t.label, selected = t == tab, onClick = { tab = t })
      }
      Spacer(Modifier.weight(1f))
      TextButton(onClick = onSavePreset) { Text("Save layout") }
    }

    // Fixed height: the canvas above must not jump around while cells are being tapped.
    Column(modifier = Modifier.fillMaxWidth().height(PANEL_CONTENT_HEIGHT), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      when (tab) {
        LayoutTab.GRID -> GridTab(grid, onGridChange)
        LayoutTab.OFFSET -> OffsetTab(grid, selection, onGridChange)
        LayoutTab.MERGE -> MergeTab(grid, selection, onGridChange, onClearSelection)
      }
    }
  }
}

private val PANEL_CONTENT_HEIGHT = 232.dp

@Composable
private fun TabLabel(text: String, selected: Boolean, onClick: () -> Unit) {
  TextButton(onClick = onClick, contentPadding = ButtonDefaults.TextButtonContentPadding) {
    Text(
      text,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

// ---- Grid: size and spacing

@Composable
private fun GridTab(grid: GridSpec, onGridChange: ((GridSpec) -> GridSpec) -> Unit) {
  Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Stepper("Rows", grid.rows, GridLayout.canAddRow(grid), Modifier.weight(1f)) { v ->
      onGridChange { it.copy(rows = v) }
    }
    Stepper("Columns", grid.columns, GridLayout.canAddColumn(grid), Modifier.weight(1f)) { v ->
      onGridChange { it.copy(columns = v) }
    }
  }
  if (!GridLayout.canAddRow(grid) && !GridLayout.canAddColumn(grid)) {
    Hint("Up to ${GridLayout.MAX_CELLS} photos per layout.")
  }
  LabeledSlider("Spacing", grid.gap, 0f..0.08f, percent(grid.gap / 0.08f)) { v -> onGridChange { it.copy(gap = v) } }
  LabeledSlider("Top", grid.marginTop, 0f..0.4f, percent(grid.marginTop)) { v ->
    onGridChange { it.copy(marginTop = v) }
  }
  LabeledSlider("Bottom", grid.marginBottom, 0f..0.4f, percent(grid.marginBottom)) { v ->
    onGridChange { it.copy(marginBottom = v) }
  }
}

@Composable
private fun Stepper(label: String, value: Int, canAdd: Boolean, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.weight(1f))
    IconButton(onClick = { onChange(value - 1) }, enabled = value > 1) {
      Icon(AppIcons.Remove, contentDescription = "Fewer $label".lowercase())
    }
    Text("$value", style = MaterialTheme.typography.titleMedium)
    IconButton(onClick = { onChange(value + 1) }, enabled = canAdd) {
      Icon(AppIcons.Add, contentDescription = "More $label".lowercase())
    }
  }
}

// ---- Offset: shift every other / cascading / individual columns or rows

@Composable
private fun OffsetTab(grid: GridSpec, selection: Set<String>, onGridChange: ((GridSpec) -> GridSpec) -> Unit) {
  Segmented(
    options = listOf(OffsetAxis.NONE to "None", OffsetAxis.COLUMNS to "Columns", OffsetAxis.ROWS to "Rows"),
    selected = grid.offsetAxis,
  ) { axis -> onGridChange { GridLayout.withAxis(it, axis) } }

  if (grid.offsetAxis == OffsetAxis.NONE) {
    Hint("Shift columns or rows. A shifted one holds one photo less, so nothing gets cut off.")
    return
  }
  val lineName = if (grid.offsetAxis == OffsetAxis.ROWS) "row" else "column"
  if (!GridLayout.canOffset(grid)) {
    Hint("Each $lineName needs at least 2 cells to shift.")
    return
  }

  Segmented(
    options =
      listOf(OffsetPattern.ALTERNATE to "Alternate", OffsetPattern.CASCADE to "Cascade", OffsetPattern.CUSTOM to "Custom"),
    selected = grid.offsetPattern,
  ) { pattern -> onGridChange { GridLayout.withPattern(it, pattern) } }

  if (grid.offsetPattern != OffsetPattern.CUSTOM) {
    LabeledSlider("Shift", grid.offsetAmount, 0f..1f, percent(grid.offsetAmount)) { v ->
      onGridChange { it.copy(offsetAmount = v) }
    }
    // Which side the pattern starts from.
    val rows = grid.offsetAxis == OffsetAxis.ROWS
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

  val line = GridLayout.selectedLine(grid, selection)
  if (line == null) {
    Hint("Tap a cell to adjust its $lineName.")
    return
  }
  val offset = GridLayout.lineOffsets(grid)[line]
  Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
      "${lineName.replaceFirstChar { it.uppercase() }} ${line + 1}",
      style = MaterialTheme.typography.titleMedium,
    )
    Spacer(Modifier.weight(1f))
    Text("Shifted", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.width(8.dp))
    Switch(
      checked = offset != null,
      onCheckedChange = { on -> onGridChange { GridLayout.withLineOffset(it, line, if (on) 0.5f else null) } },
      colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
    )
  }
  if (offset != null) {
    LabeledSlider("Shift", offset, 0f..1f, percent(offset)) { v -> onGridChange { GridLayout.withLineOffset(it, line, v) } }
  }
}

// ---- Merge: join selected cells whose borders line up

@Composable
private fun MergeTab(
  grid: GridSpec,
  selection: Set<String>,
  onGridChange: ((GridSpec) -> GridSpec) -> Unit,
  onClearSelection: () -> Unit,
) {
  val candidate = GridLayout.mergeCandidate(grid, selection)
  val mergedSelected = selection.filter { id -> GridLayout.regionOf(grid, id)?.let { it.lineStart != it.lineEnd || it.indexStart != it.indexEnd } == true }

  Hint(
    when {
      selection.isEmpty() -> "Tap cells to select them. Cells can merge when together they form a rectangle."
      candidate != null -> "${selection.size} selected. Ready to merge."
      selection.size == 1 && mergedSelected.isNotEmpty() -> "Merged cell selected. Split it, or add cells to merge."
      selection.size == 1 -> "Select the cells to join with it."
      else -> "Can't merge: the selection must form a rectangle with matching borders."
    }
  )
  Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Button(
      onClick = {
        candidate?.let { region -> onGridChange { GridLayout.merge(it, region) } }
        onClearSelection()
      },
      enabled = candidate != null,
    ) {
      Text("Merge")
    }
    if (mergedSelected.isNotEmpty()) {
      OutlinedButton(
        onClick = {
          onGridChange { g -> mergedSelected.fold(g) { acc, id -> GridLayout.split(acc, id) } }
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

// ---- Small building blocks

@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
  SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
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
            activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
      ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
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
    Text(
      label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(64.dp),
    )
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
      modifier = Modifier.width(44.dp).padding(start = 8.dp),
    )
  }
}

@Composable
private fun Hint(text: String) {
  Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun percent(fraction: Float) = "${(fraction * 100).roundToInt()}%"
