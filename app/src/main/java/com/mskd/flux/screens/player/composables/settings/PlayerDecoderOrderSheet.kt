package com.mskd.flux.screens.player.composables.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.features.player.ui.DecoderOrderList
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.decoder_mode_fallback_note
import flux.shared.generated.resources.decoder_order
import flux.shared.generated.resources.validate
import org.jetbrains.compose.resources.stringResource

/**
 * Reorders a draft of [decoderOrder]: nothing reaches the player before it is validated, and leaving the
 * sheet drops it. [modeInUse] can differ from the first of the order after a fallback.
 */
@Composable
fun PlayerDecoderOrderSheet(
    modeInUse: DecoderMode,
    decoderOrder: List<DecoderMode>,
    sendIntent: (PlayerIntent) -> Unit
) {

    var draft by remember { mutableStateOf(decoderOrder) }

    FluxDialog(
        title = stringResource(Res.string.decoder_order),
        onDismiss = { sendIntent(PlayerIntent.ShowSettings(sheet = null)) },
        validate = ButtonEntry(
            text = stringResource(Res.string.validate),
            action = {
                sendIntent(PlayerIntent.SetDecoderOrder(order = draft))
                sendIntent(PlayerIntent.ShowSettings(sheet = null))
            }
        ),
        onBack = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings)) },
        scrollable = false,
    ) {

        BackGesture {
            sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings))
        }

        DecoderOrderList(
            order = draft,
            onOrderChange = { draft = it },
            modeInUse = modeInUse,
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

@FluxPreview
@Composable
fun PlayerDecoderOrderSheet_Preview() {
    FluxTheme {
        PlayerDecoderOrderSheet(modeInUse = DecoderMode.HW, decoderOrder = DecoderMode.entries, sendIntent = {})
    }
}
