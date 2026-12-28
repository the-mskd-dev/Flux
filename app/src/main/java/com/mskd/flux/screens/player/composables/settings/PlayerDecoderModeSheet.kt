package com.mskd.flux.screens.player.composables.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.features.player.presentation.descriptionResource
import com.mskd.flux.features.player.presentation.label
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.components.items.RadioListItem
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.decoder_mode
import org.jetbrains.compose.resources.stringResource

/** [selectedMode] is the mode in use, which can differ from the saved one after a fallback. */
@Composable
fun PlayerDecoderModeSheet(
    selectedMode: DecoderMode,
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
                        sendIntent(PlayerIntent.SelectDecoderMode(mode = mode))
                        sendIntent(PlayerIntent.ShowSettings(sheet = null))
                    }
                )

            }
        }

    }

}

@FluxPreview
@Composable
fun PlayerDecoderModeSheet_Preview() {
    FluxTheme {
        PlayerDecoderModeSheet(selectedMode = DecoderMode.HW, sendIntent = {})
    }
}
