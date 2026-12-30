package com.mskd.flux.features.playerCustomization.ui.composables

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.ui.DecoderOrderList
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.decoder_mode_fallback_note
import flux.shared.generated.resources.decoder_order
import flux.shared.generated.resources.validate
import org.jetbrains.compose.resources.stringResource

/** Reorders a draft of [order]: only [onValidate] hands it over, and dismissing drops it. */
@Composable
fun DecoderOrderDialog(
    order: List<DecoderMode>,
    onValidate: (List<DecoderMode>) -> Unit,
    onDismiss: () -> Unit
) {

    var draft by remember { mutableStateOf(order) }

    FluxDialog(
        title = stringResource(Res.string.decoder_order),
        onDismiss = onDismiss,
        validate = ButtonEntry(
            text = stringResource(Res.string.validate),
            action = { onValidate(draft) }
        ),
        scrollable = false,
    ) {

        DecoderOrderList(
            order = draft,
            onOrderChange = { draft = it },
            footer = {
                Text.Adaptive(
                    modifier = Modifier.padding(top = Design.Space.small, start = Design.Space.medium, end = Design.Space.medium),
                    text = stringResource(Res.string.decoder_mode_fallback_note),
                    style = Text.Style.cardLabel(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        )

    }

}
