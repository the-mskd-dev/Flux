package com.mskd.flux.utils.extensions

import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes

expect fun Long.timeDescription(withoutSeconds: Boolean = false): String

fun Long.formatMinSec(): String {
    if (this <= 0L) return "00:00"

    val totalSeconds = this / 1000
    val minutes = totalSeconds / 60
    val remainingSeconds = totalSeconds % 60
    val hours = minutes / 60
    val remainingMinutes = minutes % 60

    return if (hours > 0) {
        "${hours.pad()}:${remainingMinutes.pad()}:${remainingSeconds.pad()}"
    } else {
        "${minutes.pad()}:${remainingSeconds.pad()}"
    }
}

private fun Long.pad(): String = toString().padStart(2, '0')

val Int.minToMs : Long get() = this.minutes.inWholeMilliseconds

val Float.toRating: String
    get() {
        if (!isFinite() || this <= 0f) return "-"
        val scaled = (this * 100).roundToInt()
        val whole = scaled / 100
        val fraction = scaled % 100
        return when {
            fraction == 0 -> "$whole"
            fraction % 10 == 0 -> "$whole.${fraction / 10}"
            else -> "$whole.${fraction.toString().padStart(2, '0')}"
        }
    }