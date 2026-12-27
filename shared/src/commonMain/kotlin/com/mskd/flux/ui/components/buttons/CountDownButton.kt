package com.mskd.flux.ui.components.buttons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.text.Text
import kotlin.math.roundToInt

/**
 * Stateless countdown button with a smooth left-to-right background progress fill.
 * All timing state ([remainingSeconds], [totalSeconds], [isPaused]) is owned by the caller.
 */
@Composable
fun CountDownButton(
    text: String,
    maxWidthReferenceText: String,
    remainingSeconds: Int,
    totalSeconds: Int,
    isPaused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer,
) {
    val size = ButtonDefaults.MediumContainerHeight
    val contentColor = contentColorFor(backgroundColor)
    val fillColor = contentColor.copy(alpha = 0.16f)
    val fillProgress = remember { Animatable(0f) }

    LaunchedEffect(remainingSeconds, totalSeconds, isPaused) {
        val safeTotal = totalSeconds.coerceAtLeast(1)
        val startFraction = ((safeTotal - remainingSeconds).toFloat() / safeTotal).coerceIn(0f, 1f)
        val endFraction = ((safeTotal - remainingSeconds + 1).toFloat() / safeTotal).coerceIn(0f, 1f)

        if (fillProgress.value < startFraction || fillProgress.value > endFraction) {
            fillProgress.snapTo(startFraction)
        }

        if (isPaused) {
            fillProgress.stop()
        } else {
            val stepSpan = (endFraction - startFraction).coerceAtLeast(0.0001f)
            val remainingRatio = ((endFraction - fillProgress.value) / stepSpan).coerceIn(0f, 1f)
            val durationMillis = (1000f * remainingRatio).roundToInt().coerceAtLeast(0)
            fillProgress.animateTo(
                targetValue = endFraction,
                animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing),
            )
        }
    }

    Button(
        modifier = modifier.heightIn(min = size),
        onClick = onClick,
        shape = ButtonDefaults.shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(0.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 6.dp,
            pressedElevation = 6.dp,
            hoveredElevation = 4.dp,
            focusedElevation = 6.dp,
        ),
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = ButtonDefaults.MinWidth, minHeight = size)
                .drawBehind {
                    drawRect(
                        color = fillColor,
                        size = Size(
                            width = this.size.width * fillProgress.value.coerceIn(0f, 1f),
                            height = this.size.height,
                        ),
                    )
                }
                .padding(ButtonDefaults.contentPaddingFor(size)),
            contentAlignment = Alignment.Center,
        ) {
            // Invisible reference text stabilizes button width across digit changes (e.g. 10 -> 9)
            Text.Button.Default(
                text = maxWidthReferenceText,
                color = Color.Transparent,
                modifier = Modifier.clearAndSetSemantics { },
            )
            Text.Button.Default(
                text = text,
                color = contentColor,
            )
        }
    }
}

@FluxPreview
@Composable
fun CountDownButton_Preview() {
    FluxThemePreview {
        Column(
            modifier = Modifier.padding(Design.Space.medium),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
        ) {
            CountDownButton(
                text = "Next episode (7sec)",
                maxWidthReferenceText = "Next episode (10sec)",
                remainingSeconds = 7,
                totalSeconds = 10,
                isPaused = false,
                onClick = {},
            )
            CountDownButton(
                text = "Next episode (3sec)",
                maxWidthReferenceText = "Next episode (10sec)",
                remainingSeconds = 3,
                totalSeconds = 10,
                isPaused = true,
                onClick = {},
            )
        }
    }
}
