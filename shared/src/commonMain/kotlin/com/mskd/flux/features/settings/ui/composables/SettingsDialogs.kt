package com.mskd.flux.features.settings.ui.composables

import androidx.compose.runtime.Composable
import com.mskd.flux.features.settings.domain.model.SettingsDialog
import com.mskd.flux.features.settings.presentation.SettingsIntent
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.sync_library
import flux.shared.generated.resources.sync_library_dialog
import flux.shared.generated.resources.validate
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsDialogs(
    dialog: SettingsDialog?,
    sendIntent: (SettingsIntent) -> Unit
) {

    when (dialog) {
        SettingsDialog.SYNC_CATALOG -> {
            SettingsFullSyncDialog(
                sendIntent = sendIntent,
                onDismiss = { sendIntent(SettingsIntent.ShowSettingsDialog(dialog = null)) }
            )
        }
        else -> {}
    }

}

@Composable
fun SettingsFullSyncDialog(
    sendIntent: (SettingsIntent) -> Unit,
    onDismiss: () -> Unit
) {

    FluxDialog(
        onDismiss = onDismiss,
        validate = ButtonEntry(
            text = stringResource(Res.string.validate),
            action = { sendIntent(SettingsIntent.ProceedFullSync) }
        ),
        title = stringResource(Res.string.sync_library),
        content = {
            Text.Content.Body(text = stringResource(Res.string.sync_library_dialog))
        }
    )

}