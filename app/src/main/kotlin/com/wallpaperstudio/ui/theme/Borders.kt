package com.wallpaperstudio.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** Coloured buttons get a defined edge drawn in their own text colour. */
val ButtonBorderWidth = 1.5.dp

/** Border for an orange filled button; none while disabled, when the button is grey. */
@Composable
fun filledButtonBorder(enabled: Boolean = true): BorderStroke? =
  if (enabled) BorderStroke(ButtonBorderWidth, MaterialTheme.colorScheme.onPrimary) else null

/** Border for a tonal (dark orange) button, whose text is orange. */
@Composable
fun tonalButtonBorder(enabled: Boolean = true): BorderStroke? =
  if (enabled) BorderStroke(ButtonBorderWidth, MaterialTheme.colorScheme.onSecondaryContainer) else null
