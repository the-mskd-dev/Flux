package com.mskd.flux.utils.extensions

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import java.util.Locale

internal actual fun formatTimeDescription(
    hours: Long,
    minutes: Long,
    seconds: Long?,
): String {
    val measures = buildList {
        if (hours > 0) add(Measure(hours, MeasureUnit.HOUR))
        if (minutes > 0) add(Measure(minutes, MeasureUnit.MINUTE))
        if (seconds != null) add(Measure(seconds, MeasureUnit.SECOND))
    }
    if (measures.isEmpty()) return ""

    val formatted = try {
        MeasureFormat
            .getInstance(Locale.getDefault(), MeasureFormat.FormatWidth.SHORT)
            ?.formatMeasures(*measures.toTypedArray())
    } catch (_: Exception) {
        null
    }

    return formatted.takeUnless { it.isNullOrEmpty() }
        ?: formatTimeDescriptionFallback(hours, minutes, seconds)
}
