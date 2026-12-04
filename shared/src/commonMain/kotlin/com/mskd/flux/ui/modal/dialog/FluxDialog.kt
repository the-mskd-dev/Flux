package com.mskd.flux.ui.modal.dialog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.components.buttons.FluxTextButton
import com.mskd.flux.ui.components.buttons.SmallButton
import com.mskd.flux.ui.components.containers.CenteredRow
import com.mskd.flux.ui.fillMaxWidthWithLimit
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.LocalModalHost
import com.mskd.flux.ui.modal.ModalEntry
import com.mskd.flux.ui.modal.ModalHostState
import com.mskd.flux.ui.modal.scrim.ScrimBackground
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.motion.expressivePress
import com.mskd.flux.ui.text.Text
import dev.chrisbanes.haze.HazeState
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.cancel
import flux.shared.generated.resources.validate
import org.jetbrains.compose.resources.stringResource

@Composable
fun FluxDialogHost(
    host: ModalHostState,
    hazeState: HazeState,
) {

    val current = host.entry as? ModalEntry.Dialog
    val holder = remember { arrayOfNulls<ModalEntry.Dialog>(1) }
    if (current != null) holder[0] = current
    val entry = current ?: holder[0]

    val currentOwner = if (current != null) host.owner else null
    val ownerHolder = remember { arrayOfNulls<Any>(1) }
    if (currentOwner != null) ownerHolder[0] = currentOwner
    val dialogOwner = currentOwner ?: ownerHolder[0]

    val visible = host.visible && current != null

    if (visible) {
        BackGesture(enabled = true, onBack = { entry?.onDismiss?.invoke() })
    }

    Box(modifier = Modifier.fillMaxSize()) {

        ScrimBackground(
            isVisible = visible,
            hazeState = hazeState,
            entry = entry
        )

        val dialogTransition = Motion.dialogContentTransform()

        // Sheet
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.Center)
                .safeDrawingPadding()
                .padding(horizontal = Design.Space.large, vertical = Design.Space.medium),
            enter = Motion.dialogEnter(),
            exit = Motion.dialogExit()
        ) {

            AnimatedContent(
                targetState = dialogOwner,
                contentAlignment = Alignment.Center,
                transitionSpec = { dialogTransition },
                label = "FluxDialogContentTransition"
            ) { activeOwner ->

                val slotEntry = remember { arrayOfNulls<ModalEntry.Dialog>(1) }
                if (activeOwner === host.owner && current != null) {
                    slotEntry[0] = current
                }

                FluxDialogContent(
                    entry = slotEntry[0]
                )

            }

        }

    }

}

@Composable
internal fun FluxDialogContent(
    entry: ModalEntry.Dialog?
) {

    Surface(
        modifier = Modifier
            .fillMaxWidthWithLimit()
            .heightIn(max = 700.dp),
        shape = Design.Dialog.shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
        ) {

            CenteredRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Design.Space.medium)
                    .padding(horizontal = Design.Space.medium),
                start = entry?.onBack?.let {

                    {
                        SmallButton(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            onClick = it,
                            containerColor = Design.Dialog.background(),
                            contentColor = Design.Dialog.content(),
                            contentDescription = "back button"
                        )
                    }

                },
                center = {

                    Text.Dialog.Title(
                        text = entry?.title,
                        textAlign = TextAlign.Center
                    )

                }
            )

            Column(modifier = Modifier
                .weight(1f, fill = false)
                .padding(all = Design.Space.medium)
                .clip(Design.Dialog.shape)
                .background(Design.Dialog.background())
                .then(if (entry?.scrollable ?: true) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(all = Design.Space.medium)
            ) {
                entry?.content(this)
            }

            if (entry?.cancel != null || entry?.validate != null) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Design.Space.medium)
                        .padding(bottom = Design.Space.medium),
                    horizontalArrangement = Arrangement.spacedBy(Design.Space.small, Alignment.End),
                ) {

                    entry.cancel?.let {
                        FluxTextButton(
                            text = it.text,
                            onClick = it.action,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    entry.validate?.let {
                        Button(
                            modifier = Modifier.expressivePress(),
                            onClick = it.action,
                            content = {
                                Text.Button.Default(
                                    text = it.text
                                )
                            },
                            shape = CircleShape
                        )
                    }

                }

            }

        }

    }

}

/**
 * Simple AlertDialog with Cancel and Validate buttons
 */
@Composable
fun FluxDialog(
    title: String? = null,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null,
    cancel: ButtonEntry? = ButtonEntry(
        text = stringResource(Res.string.cancel),
        action = onDismiss
    ),
    validate: ButtonEntry? = null,
    isVisible: Boolean = true,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {

    val host = LocalModalHost.current
    val owner = remember { Any() }

    SideEffect {
        if (isVisible) {
            host.owner = owner
            host.entry = ModalEntry.Dialog(
                onDismiss = onDismiss,
                cancel = cancel,
                validate = validate,
                title = title,
                scrollable = scrollable,
                onBack = onBack,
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = Design.Space.large, vertical = Design.Space.medium),
            contentAlignment = Alignment.Center
        ) {

            FluxDialogContent(
                entry = ModalEntry.Dialog(
                    title = "FluxDialog",
                    onBack = {},
                    validate = ButtonEntry(
                        text = stringResource(Res.string.validate),
                        action = {}
                    ),
                    cancel = ButtonEntry(
                        text = stringResource(Res.string.cancel),
                        action = {}
                    ),
                    onDismiss = {},
                    content = {

                        Text.Content.Body(
                            text = "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum."
                        )
                    },
                )
            )

        }

    }
}