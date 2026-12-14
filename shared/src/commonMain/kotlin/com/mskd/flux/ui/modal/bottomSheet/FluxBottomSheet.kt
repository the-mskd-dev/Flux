package com.mskd.flux.ui.modal.bottomSheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.fillMaxWidthWithLimit
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.LocalModalHost
import com.mskd.flux.ui.modal.ModalEntry
import com.mskd.flux.ui.modal.ModalHostState
import com.mskd.flux.ui.modal.scrim.ScrimBackground
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.text.Text
import dev.chrisbanes.haze.HazeState


/** The sheet takes at most this fraction of the available height; its content scrolls beyond. */
private const val MAX_SHEET_HEIGHT_FRACTION = 0.6f

@Composable
fun FluxBottomSheetHost(
    host: ModalHostState,
    hazeState: HazeState,
) {

    val current = host.entry as? ModalEntry.BottomSheet
    val holder = remember { arrayOfNulls<ModalEntry.BottomSheet>(1) }
    if (current != null) holder[0] = current
    val entry = current ?: holder[0]

    val visible = host.visible && current != null

    if (visible) {
        BackGesture(enabled = true, onBack = { entry?.onDismiss?.invoke() })
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {

        val maxSheetHeight = maxHeight * MAX_SHEET_HEIGHT_FRACTION

        ScrimBackground(
            isVisible = visible,
            hazeState = hazeState,
            entry = entry
        )

        // Sheet
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(
                    WindowInsets.navigationBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Horizontal)
                ),
            enter = slideInVertically(animationSpec = Motion.defaultEffects()) { it } +
                fadeIn(animationSpec = Motion.defaultEffects()),
            exit = slideOutVertically(animationSpec = Motion.fastEffects()) { it } +
                fadeOut(animationSpec = Motion.fastEffects())
        ) {
            FluxBottomSheetContent(
                entry = entry,
                maxSheetHeight = maxSheetHeight
            )
        }

    }

}

@Composable
internal fun FluxBottomSheetContent(
    entry: ModalEntry.BottomSheet?,
    maxSheetHeight: Dp
) {

    Surface(
        modifier = Modifier.fillMaxWidthWithLimit(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            verticalArrangement = Arrangement.spacedBy(Design.Space.small)
        ) {

            Box(
                modifier = Modifier
                    .padding(top = Design.Space.medium)
                    .padding(horizontal = Design.Space.medium),
                contentAlignment = Alignment.Center
            ) {

                Text.Dialog.Title(
                    modifier = Modifier.fillMaxWidth(1f),
                    text = entry?.title,
                    textAlign = TextAlign.Center
                )

                entry?.top?.let {
                    Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                        it.invoke()
                    }
                }

            }

            Column(modifier = Modifier
                .weight(1f, fill = false)
                .padding(all = Design.Space.medium)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .clip(Design.Dialog.shape)
                .background(Design.Dialog.background())
                .then(if (entry?.scrollable ?: true) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(all = Design.Space.medium)
            ) {
                entry?.content(this)
            }

        }

    }

}

@Composable
fun FluxBottomSheet(
    isVisible: Boolean,
    title: String? = null,
    onDismiss: () -> Unit,
    scrollable: Boolean = true,
    top: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalModalHost.current
    val owner = remember { Any() }

    SideEffect {
        if (isVisible) {
            host.owner = owner
            host.entry = ModalEntry.BottomSheet(
                title = title,
                onDismiss = onDismiss,
                scrollable = scrollable,
                top = top,
                content = content
            )
            host.visible = true
        } else if (host.owner === owner) {
            host.visible = false
        }
    }

    DisposableEffect(owner) {
        onDispose { if (host.owner === owner) host.visible = false }
    }
}

@Preview
@Composable
fun FluxDialogContent_Preview() {
    FluxThemePreview {

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {

            val maxSheetHeight = maxHeight * MAX_SHEET_HEIGHT_FRACTION

            FluxBottomSheetContent(
                entry = ModalEntry.BottomSheet(
                    title = "FluxBottomSheet",
                    onDismiss = {},
                    content = {

                        Text.Content.Body(
                            text = "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum."
                        )
                    },
                ),
                maxSheetHeight = maxSheetHeight
            )

        }

    }
}