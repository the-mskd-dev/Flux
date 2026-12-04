package com.mskd.flux.ui.components.containers

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout

@Composable
fun CenteredRow(
    modifier: Modifier = Modifier,
    start: (@Composable () -> Unit)? = null,
    center: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box { start?.invoke() }
            Box { center() }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)

        val startP = measurables[0].measure(loose)

        val maxCenter = (constraints.maxWidth - 2 * startP.width).coerceAtLeast(0)
        val centerP = measurables[1].measure(loose.copy(maxWidth = maxCenter))

        val width = constraints.maxWidth
        val height = maxOf(startP.height, centerP.height)
            .coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(width, height) {
            startP.placeRelative(0, (height - startP.height) / 2)
            centerP.placeRelative(
                (width - centerP.width) / 2,
                (height - centerP.height) / 2,
            )
        }
    }
}