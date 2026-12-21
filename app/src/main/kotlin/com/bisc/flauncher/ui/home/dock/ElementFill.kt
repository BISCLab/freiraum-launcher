package com.bisc.flauncher.ui.home.dock

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape

/** The fill of a part, the one way every box draws it: its color or gradient. [minAlpha]: at
 *  least this solid, e.g. a menu that must stay readable. */
fun Modifier.elementFill(colors: ElementColors, shape: Shape = RectangleShape, minAlpha: Float = 0f): Modifier =
    background(colors.background, shape, colors.backgroundAlpha.coerceAtLeast(minAlpha))
