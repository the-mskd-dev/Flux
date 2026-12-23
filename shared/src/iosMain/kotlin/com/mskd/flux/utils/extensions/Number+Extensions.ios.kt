package com.mskd.flux.utils.extensions

import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateComponentsFormatter
import platform.Foundation.NSDateComponentsFormatterUnitsStyleAbbreviated
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitSecond

internal actual fun formatTimeDescription(
    hours: Long,
    minutes: Long,
    seconds: Long?,
): String {
    if (hours == 0L && minutes == 0L && seconds == null) return ""

    val components = NSDateComponents().apply {
        if (hours > 0) setHour(hours)
        if (minutes > 0) setMinute(minutes)
        if (seconds != null) setSecond(seconds)
    }

    val formatter = NSDateComponentsFormatter().apply {
        unitsStyle = NSDateComponentsFormatterUnitsStyleAbbreviated
        allowedUnits = NSCalendarUnitHour or NSCalendarUnitMinute or NSCalendarUnitSecond
        zeroFormattingBehavior = 0u
    }

    val formatted = formatter.stringFromDateComponents(components)
    return formatted.takeUnless { it.isNullOrEmpty() }
        ?: formatTimeDescriptionFallback(hours, minutes, seconds)
}
