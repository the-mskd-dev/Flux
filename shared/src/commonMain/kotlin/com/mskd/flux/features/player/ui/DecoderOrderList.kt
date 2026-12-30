package com.mskd.flux.features.player.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.decoder_order_move_down
import flux.shared.generated.resources.decoder_order_move_up
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue

private const val FOOTER_KEY = "footer"

/**
 * The Decoder modes ranked by [order], reordered by dragging a row by its handle. [onOrderChange] is
 * called once a drag ends, or for each "move up" or "move down" accessibility action. The row of
 * [modeInUse], if any, is marked.
 *
 * The list scrolls by itself, so its parent must not. [footer] scrolls with the rows.
 */
@Composable
fun DecoderOrderList(
    order: List<DecoderMode>,
    onOrderChange: (List<DecoderMode>) -> Unit,
    modifier: Modifier = Modifier,
    modeInUse: DecoderMode? = null,
    footer: @Composable (() -> Unit)? = null,
) {

    val spacing = Design.Space.small
    val spacingPx = with(LocalDensity.current) { spacing.toPx() }
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val drag = remember { DecoderOrderDrag() }
    val shownOrder = if (drag.mode == null) order else drag.order

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {

        itemsIndexed(items = shownOrder, key = { _, mode -> mode }) { index, mode ->

            val isDragged = drag.mode == mode
            // Brings the row from where the finger left it to its rank
            val settle = remember { Animatable(0f) }
            val isMoving = isDragged || settle.isRunning
            val settleSpec = Motion.fastSpatial<Float>()
            val moveUp = stringResource(Res.string.decoder_order_move_up)
            val moveDown = stringResource(Res.string.decoder_order_move_down)
            val draggableState = rememberDraggableState { delta ->
                val hasMoved = drag.dragBy(mode, delta, spacingPx, isVisible = listState::isVisible)
                if (hasMoved) {
                    listState.keepPosition()
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                }
            }

            // A row disposed off screen would lose its gesture without ever ending the drag
            if (isMoving) {
                val container = LocalPinnableContainer.current
                DisposableEffect(container) {
                    val handle = container?.pin()
                    onDispose { handle?.release() }
                }
            }

            Row(
                modifier = Modifier
                    .animateItem(
                        fadeInSpec = null,
                        // The moving row is placed by its own offset, which this animation would add to
                        placementSpec = if (isMoving) null else Motion.defaultSpatial(),
                        fadeOutSpec = null,
                    )
                    .onSizeChanged { drag.heights[mode] = it.height }
                    .zIndex(if (isMoving) 1f else 0f)
                    .graphicsLayer { translationY = if (drag.mode == mode) drag.offset else settle.value }
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)
            ) {

                Text.Adaptive(
                    text = "${index + 1}",
                    style = Text.Style.listBody(),
                )

                DecoderItem(
                    mode = mode,
                    isInUse = mode == modeInUse,
                    isDragged = isDragged,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        customActions = listOfNotNull(
                            CustomAccessibilityAction(moveUp) {
                                listState.keepPosition()
                                onOrderChange(order.moved(from = index, to = index - 1))
                                true
                            }.takeIf { index > 0 },
                            CustomAccessibilityAction(moveDown) {
                                listState.keepPosition()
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
                        onDragStarted = {
                            if (drag.start(mode, order, offset = settle.value)) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                settle.snapTo(0f)
                            }
                        },
                        onDragStopped = {
                            if (drag.mode == mode) {
                                // Before the drag ends, so that the row never shows at its rank for a frame
                                settle.snapTo(drag.offset)
                                onOrderChange(drag.stop())
                                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                settle.animateTo(0f, settleSpec)
                            }
                        },
                    )
                )

            }

        }

        footer?.let {
            item(key = FOOTER_KEY) { it() }
        }

    }

}

private fun LazyListState.isVisible(mode: DecoderMode): Boolean =
    layoutInfo.visibleItemsInfo.any { it.key == mode }

/** To call with a change of order: the list would otherwise scroll to follow its first visible row. */
private fun LazyListState.keepPosition() =
    requestScrollToItem(firstVisibleItemIndex, firstVisibleItemScrollOffset)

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

    /** Returns false if another row is already dragged: a second finger on another handle is ignored. */
    fun start(mode: DecoderMode, order: List<DecoderMode>, offset: Float): Boolean {
        if (this.mode != null) return false
        this.mode = mode
        this.order = order
        this.offset = offset
        return true
    }

    /** Returns whether [mode] changed rank. It only takes the rank of a row that [isVisible]. */
    fun dragBy(
        mode: DecoderMode,
        delta: Float,
        spacing: Float,
        isVisible: (DecoderMode) -> Boolean,
    ): Boolean {
        if (this.mode != mode) return false
        val initialOrder = order
        offset += delta

        // The row takes its neighbour's rank once past its middle, and the offset is rebased on that rank
        while (true) {
            val index = order.indexOf(mode)
            val direction = if (offset > 0) 1 else -1
            val height = order.getOrNull(index + direction)?.takeIf(isVisible)?.let(heights::get)
            if (height == null) {
                // No rank to take on that side
                offset = 0f
                break
            }
            if (offset.absoluteValue <= height / 2f + spacing) break
            order = order.moved(from = index, to = index + direction)
            offset -= direction * (height + spacing)
        }

        return order != initialOrder
    }

    /** Ends the drag and returns the order it leaves. */
    fun stop(): List<DecoderMode> {
        mode = null
        offset = 0f
        return order
    }

}

private fun List<DecoderMode>.moved(from: Int, to: Int): List<DecoderMode> =
    toMutableList().apply { add(to, removeAt(from)) }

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
