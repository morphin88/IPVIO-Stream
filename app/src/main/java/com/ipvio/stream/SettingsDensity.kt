package com.ipvio.stream

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** True inside a settings sub page (T-440): shared rows, buttons and fields take the dense measures there. */
internal val LocalDenseSettings = compositionLocalOf { false }

@Composable
internal fun settingsMetrics(): SettingsMetrics = SettingsDensityLogic.metrics(LocalDenseSettings.current)
