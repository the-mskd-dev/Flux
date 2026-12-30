package com.mskd.flux.features.player.presentation

import kotlin.math.roundToInt

class AmbientLevelStepper(
    initialPercent: Int,
    private val minPercent: Int,
    private val maxPercent: Int = 100,
) {
    private var exactPercent: Float = initialPercent.coerceIn(minPercent, maxPercent).toFloat()

    val currentPercent: Int
        get() = exactPercent.roundToInt().coerceIn(minPercent, maxPercent)

    fun step(deltaFraction: Float): Int {
        if (deltaFraction.isNaN()) return currentPercent
        exactPercent = (exactPercent + deltaFraction * 100f)
            .coerceIn(minPercent.toFloat(), maxPercent.toFloat())
        return currentPercent
    }
}
