package com.mskd.flux.ui.modal

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.mskd.flux.ui.components.buttons.ButtonEntry

@Stable
class ModalHostState {
    var visible by mutableStateOf(false)
        internal set
    internal var entry by mutableStateOf<ModalEntry?>(null)
    internal var owner by mutableStateOf<Any?>(null)
}

internal sealed class ModalEntry(
    val title: String?,
    val onDismiss: () -> Unit,
    val scrollable: Boolean,
    val content: @Composable ColumnScope.() -> Unit,
) {

    class BottomSheet(
        title: String?,
        onDismiss: () -> Unit,
        scrollable: Boolean = true,
        val top: @Composable (() -> Unit)? = null,
        content: @Composable ColumnScope.() -> Unit
    ) : ModalEntry(
        title = title,
        onDismiss = onDismiss,
        scrollable = scrollable,
        content = content
    )
    class Dialog(
        title: String?,
        onDismiss: () -> Unit,
        val onBack: (() -> Unit)? = null,
        val cancel: ButtonEntry? = null,
        val validate: ButtonEntry? = null,
        scrollable: Boolean = true,
        content: @Composable ColumnScope.() -> Unit,
    ) : ModalEntry(
        title = title,
        onDismiss = onDismiss,
        scrollable = scrollable,
        content = content
    )

    class Scrim(onDismiss: () -> Unit) : ModalEntry(
        title = null,
        onDismiss = onDismiss,
        scrollable = false,
        content = {}
    )

}

val LocalModalHost = staticCompositionLocalOf<ModalHostState> {
    error("ModalHostState not provided")
}