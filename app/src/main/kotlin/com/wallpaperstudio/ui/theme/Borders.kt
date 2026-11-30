package com.wallpaperstudio.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Coloured buttons get a defined edge drawn in their own text colour. */
val ButtonBorderWidth = 1.5.dp

/** Border for an orange filled button; none while disabled, when the button is grey. */
@Composable
fun filledButtonBorder(enabled: Boolean = true): BorderStroke? =
  if (enabled) BorderStroke(ButtonBorderWidth, MaterialTheme.colorScheme.onPrimary) else null

/**
 * Icon-button content with a border on the button's visible circle. A border modifier on the
 * button itself lands on its larger 48 dp touch area and floats outside the 40 dp circle.
 */
@Composable
fun BorderedIconContent(border: BorderStroke?, content: @Composable () -> Unit) {
  Box(
    modifier = if (border != null) Modifier.fillMaxSize().border(border, CircleShape) else Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}
