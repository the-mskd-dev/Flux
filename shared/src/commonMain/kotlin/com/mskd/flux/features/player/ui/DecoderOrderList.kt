package com.mskd.flux.features.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.presentation.descriptionResource
import com.mskd.flux.features.player.presentation.label
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.InfoTag
import com.mskd.flux.ui.components.InfoTagStyle
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.decoder_order_drag_handle
import flux.shared.generated.resources.decoder_order_in_use
import flux.shared.generated.resources.decoder_order_move_down
import flux.shared.generated.resources.decoder_order_move_up
import flux.shared.generated.resources.ic_drag_handle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue

/**
 * The Decoder modes ranked by [order], reordered by dragging a row by its handle. [onOrderChange] is
 * called once a drag ends, or for each "move up" or "move down" accessibility action. The row of
 * [modeInUse], if any, is marked.
 */
@Composable
fun DecoderOrderList(
    order: List<DecoderMode>,
    onOrderChange: (List<DecoderMode>) -> Unit,
    modifier: Modifier = Modifier,
    modeInUse: DecoderMode? = null,
) {

    val spacing = Design.Space.small
    val spacingPx = with(LocalDensity.current) { spacing.toPx() }
    val drag = remember { DecoderOrderDrag() }
    val shownOrder = if (drag.mode == null) order else drag.order

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {

        shownOrder.forEachIndexed { index, mode ->

            // Keyed, so that the row under the finger keeps its gesture when it changes rank
            key(mode) {

                val isDragged = drag.mode == mode
                val moveUp = stringResource(Res.string.decoder_order_move_up)
                val moveDown = stringResource(Res.string.decoder_order_move_down)
                val draggableState = rememberDraggableState { delta -> drag.dragBy(mode, delta, spacingPx) }

                DecoderOrderRow(
                    rank = index + 1,
                    mode = mode,
                    isInUse = mode == modeInUse,
                    isDragged = isDragged,
                    modifier = Modifier
                        .onSizeChanged { drag.heights[mode] = it.height }
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer { translationY = if (drag.mode == mode) drag.offset else 0f }
                        .semantics(mergeDescendants = true) {
                            customActions = listOfNotNull(
                                CustomAccessibilityAction(moveUp) {
                                    onOrderChange(order.moved(from = index, to = index - 1))
                                    true
                                }.takeIf { index > 0 },
                                CustomAccessibilityAction(moveDown) {
                                    onOrderChange(order.moved(from = index, to = index + 1))
                                    true
                                }.takeIf { index < shownOrder.lastIndex },
                            )
                        },
                    handleModifier = Modifier.draggable(
                        state = draggableState,
                        orientation = Orientation.Vertical,
                        // At once, so that the surrounding scroll never takes the gesture
                        startDragImmediately = true,
                        onDragStarted = { drag.start(mode, order) },
                        onDragStopped = { drag.stop(mode)?.let(onOrderChange) },
                    )
                )

            }

        }

    }

}

/** The drag in progress. Its order is read back at once by the next pointer event, before any recomposition. */
private class DecoderOrderDrag {

    var mode by mutableStateOf<DecoderMode?>(null)
        private set

    var order by mutableStateOf(emptyList<DecoderMode>())
        private set

    /** Distance from the dragged row's current rank to where the finger holds it. */
    var offset by mutableFloatStateOf(0f)
        private set

    /** Measured height of each row, in pixels: they differ when a description wraps. */
    val heights = mutableMapOf<DecoderMode, Int>()

    fun start(mode: DecoderMode, order: List<DecoderMode>) {
        // A second finger on another handle is ignored
        if (this.mode != null) return
        this.mode = mode
        this.order = order
        offset = 0f
    }

    fun dragBy(mode: DecoderMode, delta: Float, spacing: Float) {
        if (this.mode != mode) return
        offset += delta

        // The row takes its neighbour's rank once past its middle, and the offset is rebased on that rank
        while (true) {
            val index = order.indexOf(mode)
            val direction = if (offset > 0) 1 else -1
            val height = order.getOrNull(index + direction)?.let(heights::get) ?: break
            if (offset.absoluteValue <= height / 2f + spacing) break
            order = order.moved(from = index, to = index + direction)
            offset -= direction * (height + spacing)
        }

        // The first and last rows cannot leave the list
        if (order.first() == mode) offset = offset.coerceAtLeast(0f)
        if (order.last() == mode) offset = offset.coerceAtMost(0f)
    }

    /** Ends the drag of [mode] and returns the order it leaves, or null if [mode] was not being dragged. */
    fun stop(mode: DecoderMode): List<DecoderMode>? {
        if (this.mode != mode) return null
        this.mode = null
        offset = 0f
        return order
    }

}

private fun List<DecoderMode>.moved(from: Int, to: Int): List<DecoderMode> =
    toMutableList().apply { add(to, removeAt(from)) }

@Composable
private fun DecoderOrderRow(
    rank: Int,
    mode: DecoderMode,
    isInUse: Boolean,
    isDragged: Boolean,
    modifier: Modifier,
    handleModifier: Modifier,
) {

    val containerColor = if (isDragged) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Design.shapes.listItem))
            .background(containerColor)
            .padding(start = Design.Space.medium, top = Design.Space.extraSmall, bottom = Design.Space.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.medium),
    ) {

        Text.Adaptive(
            text = rank.toString(),
            style = Text.Style.listBody(),
            color = MaterialTheme.colorScheme.primary,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = Design.Space.small)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
            ) {

                Text.Adaptive(
                    text = mode.label,
                    style = Text.Style.listBody(),
                )

                if (isInUse) {
                    InfoTag(
                        text = stringResource(Res.string.decoder_order_in_use),
                        style = InfoTagStyle.Small,
                    )
                }

            }

            Text.Adaptive(
                text = stringResource(mode.descriptionResource),
                style = Text.Style.cardLabel(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

        }

        Box(
            modifier = handleModifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_drag_handle),
                contentDescription = stringResource(Res.string.decoder_order_drag_handle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

    }

}

@FluxPreview
@Composable
fun DecoderOrderList_Preview() {
    FluxThemePreview {
        DecoderOrderList(
            order = DecoderMode.entries,
            onOrderChange = {},
            modeInUse = DecoderMode.HW_PLUS,
        )
    }
}
