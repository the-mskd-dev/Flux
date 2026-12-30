package com.mskd.flux.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.absoluteValue

class RollingDirectionTracker(initialValue: Int) {
    private var lastValue: Int = initialValue

    var isIncreasing: Boolean = true
        private set

    fun update(newValue: Int): Boolean {
        if (newValue != lastValue) {
            isIncreasing = newValue > lastValue
            lastValue = newValue
        }
        return isIncreasing
    }
}

fun rollingDigitSlots(value: Int, minSlotCount: Int = 3): List<Char?> {
    val digits = value.toLong().absoluteValue.toString()
    val slotCount = maxOf(digits.length, minSlotCount.coerceAtLeast(1))
    val leadingNulls = slotCount - digits.length
    return List(slotCount) { index ->
        if (index < leadingNulls) null else digits[index - leadingNulls]
    }
}

/**
 * Displays an integer with a Material 3 Expressive per-digit odometer animation.
 *
 * Each digit slides independently in the direction of value change using [Motion.fastSpatial] and
 * [Motion.fastEffects] while [suffix] stays fixed. Tabular numerals (`tnum`) prevent horizontal jitter,
 * and semantics are merged to announce the full formatted value as a single token.
 */
@Composable
fun RollingNumber(
    value: Int,
    modifier: Modifier = Modifier,
    suffix: String = "",
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    minSlotCount: Int = 3,
) {
    val slideSpec = Motion.fastSpatial<IntOffset>()
    val fadeSpec = Motion.fastEffects<Float>()
    val sizeSpec = Motion.fastSpatial<IntSize>()

    val directionTracker = remember { RollingDirectionTracker(value) }
    val isIncreasing = directionTracker.update(value)

    val slots = rollingDigitSlots(value = value, minSlotCount = minSlotCount)
    val tabularStyle = style.copy(fontFeatureSettings = "tnum")
    val formattedText = "$value$suffix"

    Row(
        modifier = modifier.clearAndSetSemantics {
            text = AnnotatedString(formattedText)
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = value < 0,
            contentAlignment = Alignment.Center,
            label = "RollingSign",
            transitionSpec = {
                val enter = if (isIncreasing) {
                    slideInVertically(animationSpec = slideSpec) { height -> height } + fadeIn(animationSpec = fadeSpec)
                } else {
                    slideInVertically(animationSpec = slideSpec) { height -> -height } + fadeIn(animationSpec = fadeSpec)
                }
                val exit = if (isIncreasing) {
                    slideOutVertically(animationSpec = slideSpec) { height -> -height } + fadeOut(animationSpec = fadeSpec)
                } else {
                    slideOutVertically(animationSpec = slideSpec) { height -> height } + fadeOut(animationSpec = fadeSpec)
                }
                (enter togetherWith exit) using SizeTransform(clip = true) { _, _ -> sizeSpec }
            },
        ) { isNegative ->
            Text(
                text = if (isNegative) "-" else "",
                color = color,
                style = tabularStyle,
                maxLines = 1,
                softWrap = false,
            )
        }

        slots.forEachIndexed { index, digit ->
            val place = slots.size - 1 - index
            key(place) {
                AnimatedContent(
                    targetState = digit,
                    contentAlignment = Alignment.Center,
                    label = "RollingDigit_$place",
                    transitionSpec = {
                        val enter = if (isIncreasing) {
                            slideInVertically(animationSpec = slideSpec) { height -> height } + fadeIn(animationSpec = fadeSpec)
                        } else {
                            slideInVertically(animationSpec = slideSpec) { height -> -height } + fadeIn(animationSpec = fadeSpec)
                        }
                        val exit = if (isIncreasing) {
                            slideOutVertically(animationSpec = slideSpec) { height -> -height } + fadeOut(animationSpec = fadeSpec)
                        } else {
                            slideOutVertically(animationSpec = slideSpec) { height -> height } + fadeOut(animationSpec = fadeSpec)
                        }
                        (enter togetherWith exit) using SizeTransform(clip = true) { _, _ -> sizeSpec }
                    },
                ) { char ->
                    Text(
                        text = char?.toString().orEmpty(),
                        color = color,
                        style = tabularStyle,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        if (suffix.isNotEmpty()) {
            Text(
                text = suffix,
                color = color,
                style = tabularStyle,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
