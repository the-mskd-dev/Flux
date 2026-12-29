package com.mskd.flux.screens.player.composables.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.withFirst
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.features.player.presentation.descriptionResource
import com.mskd.flux.features.player.presentation.label
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.components.items.RadioListItem
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.decoder_mode
import flux.shared.generated.resources.decoder_mode_fallback_note
import org.jetbrains.compose.resources.stringResource

/**
 * [selectedMode] is the mode in use, which can differ from the first of [decoderOrder] after a fallback.
 * Picking a mode moves it to the top of the order.
 */
@Composable
fun PlayerDecoderModeSheet(
    selectedMode: DecoderMode,
    decoderOrder: List<DecoderMode>,
    sendIntent: (PlayerIntent) -> Unit
) {

    FluxDialog(
        title = stringResource(Res.string.decoder_mode),
        onDismiss = { sendIntent(PlayerIntent.ShowSettings(sheet = null)) },
        cancel = null,
        validate = null,
        scrollable = false,
        onBack = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings)) }
    ) {

        BackGesture {
            sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings))
        }

        LazyColumn(modifier = Modifier.fillMaxWidth()) {

            items(DecoderMode.entries) { mode ->

                RadioListItem(
                    text = mode.label,
                    supportingText = stringResource(mode.descriptionResource),
                    selected = mode == selectedMode,
                    onClick = {
                        sendIntent(PlayerIntent.SetDecoderOrder(order = decoderOrder.withFirst(mode)))
                        sendIntent(PlayerIntent.ShowSettings(sheet = null))
                    }
                )

            }

            // In the list, so that it scrolls with the options when the height is short
            item {
                Text.Adaptive(
                    modifier = Modifier.padding(Design.Space.medium),
                    text = stringResource(Res.string.decoder_mode_fallback_note),
                    style = Text.Style.cardLabel(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

        }

    }

}

@FluxPreview
@Composable
fun PlayerDecoderModeSheet_Preview() {
    FluxTheme {
        PlayerDecoderModeSheet(selectedMode = DecoderMode.HW, decoderOrder = DecoderMode.entries, sendIntent = {})
    }
}
