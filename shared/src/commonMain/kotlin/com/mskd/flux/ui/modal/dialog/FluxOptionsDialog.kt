package com.mskd.flux.ui.modal.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mskd.flux.core.model.core.FluxOptionsDialogState
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.ColorDot
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.components.items.RadioListItem
import com.mskd.flux.ui.text.Text
import com.mskd.flux.utils.extensions.uppercaseFirstLetter
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.validate
import org.jetbrains.compose.resources.stringResource

@Composable
fun <T, R> FluxOptionsDialog(
    state: FluxOptionsDialogState<T, R>,
    onValidate: (R) -> Unit,
    onDismiss: () -> Unit
) {

    var selectedValue by remember { mutableStateOf(state.currentValue) }

    FluxDialog(
        onDismiss = onDismiss,
        validate = ButtonEntry(
            text = stringResource(Res.string.validate),
            action = { onValidate(state.applyValue.invoke(selectedValue)) }
        ),
        title = stringResource(state.titleResId),
        content = {

            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Design.Space.medium)
            ) {

                state.options.forEach { option ->

                    val value = option.label.resolve()

                    RadioListItem(
                        text = value.uppercaseFirstLetter().orEmpty(),
                        supportingText = option.description?.resolve(),
                        selected = selectedValue == option.value,
                        onClick = { selectedValue = option.value },
                        leading = option.color?.let { { ColorDot(it) } }
                    )

                }

                state.note?.let { note ->
                    Text.Adaptive(
                        modifier = Modifier.padding(horizontal = Design.Space.medium),
                        text = note.resolve(),
                        style = Text.Style.cardLabel(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

            }

        }
    )

}