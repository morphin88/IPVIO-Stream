package com.ipvio.stream

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** T-504: [h] as a fixed height or width for something that holds text (app text size and system font size, see [TextGrowLogic]). */
@Composable
fun textRoom(h: Dp): Dp = TextGrowLogic.height(h.value, LocalDensity.current.fontScale).dp
