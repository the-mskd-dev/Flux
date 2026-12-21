package com.mskd.flux.utils.extensions

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import java.util.Locale

actual fun Long.timeDescription(withoutSeconds: Boolean): String {
    val totalSeconds = this / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    val measures = buildList {
        if (hours > 0) add(Measure(hours, MeasureUnit.HOUR))
        if (minutes > 0) add(Measure(minutes, MeasureUnit.MINUTE))
        if ((seconds > 0 || isEmpty()) && !withoutSeconds) {
            add(Measure(seconds, MeasureUnit.SECOND))
        }
    }
    if (measures.isEmpty()) return ""

    return MeasureFormat
        .getInstance(Locale.getDefault(), MeasureFormat.FormatWidth.SHORT)
        .formatMeasures(*measures.toTypedArray())
}
