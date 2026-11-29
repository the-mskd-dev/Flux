package com.mskd.flux.ui.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State

@Composable
fun animateAlphaState(
    targetValue: Float,
    label: String = "AlphaAnimation",
    finishedListener: ((Float) -> Unit)? = null
): State<Float> {
    return animateFloatAsState(
        targetValue = targetValue,
        animationSpec = Motion.slowEffects(),
        label = label,
        finishedListener = finishedListener
    )
}