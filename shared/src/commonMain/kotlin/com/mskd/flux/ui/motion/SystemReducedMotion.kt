package com.mskd.flux.ui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

@Composable
expect fun isSystemReducedMotionEnabled(): Boolean

val LocalSystemReducedMotion: ProvidableCompositionLocal<Boolean> =
    staticCompositionLocalOf { false }
