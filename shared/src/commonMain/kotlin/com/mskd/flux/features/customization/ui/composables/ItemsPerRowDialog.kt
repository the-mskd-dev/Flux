package com.mskd.flux.features.customization.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.validate
import org.jetbrains.compose.resources.stringResource

@Composable
fun ItemsPerRowDialog(
    value: Int,
    title: String,
    description: String,
    onValidate: (Int) -> Unit,
    onDismiss: () -> Unit,
) {

    var currentValue by remember { mutableIntStateOf(value) }

    FluxDialog(
        onDismiss = onDismiss,
        validate = ButtonEntry(
            text = stringResource(Res.string.validate),
            action = { onValidate(currentValue) }
        ),
        title = title,
        content = {

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Design.Space.large)
            ) {

                Text.Card.Body(description)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Design.Space.small),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Design.Space.small)
                ) {

                    Text.Card.Body("2")

                    Slider(
                        modifier = Modifier.weight(1f),
                        valueRange = 2f..5f,
                        steps = 2,
                        value = currentValue.toFloat(),
                        onValueChange = { currentValue = it.toInt() },
                    )

                    Text.Card.Body("5")

                }

            }

        }
    )

}