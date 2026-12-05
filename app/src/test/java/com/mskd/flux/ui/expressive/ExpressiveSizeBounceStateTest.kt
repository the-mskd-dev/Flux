package com.mskd.flux.ui.expressive

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.unit.IntSize
import com.mskd.flux.ui.motion.ExpressiveSizeBounceState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
class ExpressiveSizeBounceStateTest : FunSpec({

    test("first onSizeMeasured records baseline without bouncing") {
        withSizeBounceState { state ->
            state.onSizeMeasured(IntSize(300, 120))
            repeat(10) {
                advanceTimeBy(16)
                runCurrent()
                state.scale shouldBe 1f
            }
        }
    }

    test("size change dips below 1f, rebounds above 1f, and settles back to 1f") {
        withSizeBounceState { state ->
            state.onSizeMeasured(IntSize(300, 120))
            state.onSizeMeasured(IntSize(300, 320))

            var minScale = 1f
            var maxScale = 1f
            repeat(80) {
                advanceTimeBy(16)
                runCurrent()
                if (state.scale < minScale) minScale = state.scale
                if (state.scale > maxScale) maxScale = state.scale
            }

            minScale shouldBeLessThan 0.98f
            maxScale shouldBeGreaterThan 1.003f
            state.scale shouldBe 1f
        }
    }

    test("continuous multi-frame resize triggers only once instead of stacking on every frame") {
        withSizeBounceState { state ->
            state.onSizeMeasured(IntSize(300, 120))

            var minScale = 1f
            for (step in 1..20) {
                state.onSizeMeasured(IntSize(300, 120 + step * 15))
                advanceTimeBy(16)
                runCurrent()
                if (state.scale < minScale) minScale = state.scale
            }

            // A single impulse targets ~0.97f; stacking impulses every frame would drive scale far below 0.94f.
            minScale shouldBeLessThan 0.98f
            minScale shouldBeGreaterThan 0.96f
        }
    }

    test("spring overshoot pullback below 25% of excursion does not trigger a second bounce") {
        withSizeBounceState { state ->
            state.onSizeMeasured(IntSize(300, 100))

            // Simulate continuous growth up to 560px (460px excursion) over 14 frames (~224ms).
            for (step in 1..14) {
                state.onSizeMeasured(IntSize(300, 100 + step * 33))
                advanceTimeBy(16)
                runCurrent()
            }

            // Simulate 60px spring overshoot pullback (~13% of excursion) while still resizing.
            state.onSizeMeasured(IntSize(300, 530))
            advanceTimeBy(16)
            runCurrent()
            state.onSizeMeasured(IntSize(300, 500))
            advanceTimeBy(16)
            runCurrent()

            // First bounce has already recovered past its initial dip; no second dip should occur.
            var minAfterPullback = state.scale
            repeat(60) {
                advanceTimeBy(16)
                runCurrent()
                if (state.scale < minAfterPullback) {
                    minAfterPullback = state.scale
                }
            }

            minAfterPullback shouldBeGreaterThan 0.99f
        }
    }

    test("mid-resize direction reversal triggers a fresh bounce") {
        withSizeBounceState { state ->
            state.onSizeMeasured(IntSize(300, 100))

            // Grow continuously over 14 frames (~224ms) so first bounce passes its dip while resize stays active.
            for (step in 1..14) {
                state.onSizeMeasured(IntSize(300, 100 + step * 20))
                advanceTimeBy(16)
                runCurrent()
            }

            // Reverse direction well past the 25% threshold while still resizing.
            state.onSizeMeasured(IntSize(300, 260))
            var minAfterReversal = 1f
            repeat(20) {
                advanceTimeBy(16)
                runCurrent()
                if (state.scale < minAfterReversal) minAfterReversal = state.scale
            }

            minAfterReversal shouldBeLessThan 0.985f
        }
    }

    test("after settling, a subsequent size change triggers a fresh bounce") {
        withSizeBounceState { state ->
            state.onSizeMeasured(IntSize(300, 120))
            state.onSizeMeasured(IntSize(300, 320))

            repeat(80) {
                advanceTimeBy(16)
                runCurrent()
            }
            state.scale shouldBe 1f

            state.onSizeMeasured(IntSize(300, 120))
            var minScale = 1f
            repeat(30) {
                advanceTimeBy(16)
                runCurrent()
                if (state.scale < minScale) minScale = state.scale
            }

            minScale shouldBeLessThan 0.98f
        }
    }

    test("reset makes the next measurement a silent baseline again") {
        withSizeBounceState { state ->
            state.onSizeMeasured(IntSize(300, 120))
            state.reset()
            state.onSizeMeasured(IntSize(300, 400))

            repeat(10) {
                advanceTimeBy(16)
                runCurrent()
                state.scale shouldBe 1f
            }
        }
    }
})

@OptIn(ExperimentalCoroutinesApi::class)
private inline fun withSizeBounceState(
    block: TestScope.(ExpressiveSizeBounceState) -> Unit
) {
    val scope = TestScope(SizeBounceTestFrameClock())
    try {
        val state = ExpressiveSizeBounceState(scope = scope.backgroundScope)
        scope.block(state)
    } finally {
        scope.cancel()
    }
}

private class SizeBounceTestFrameClock : MonotonicFrameClock {
    private var frameTimeNanos = 0L

    override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
        delay(16L)
        frameTimeNanos += 16_000_000L
        return onFrame(frameTimeNanos)
    }
}
