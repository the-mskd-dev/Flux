package com.mskd.flux.screens.player.composables.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.features.player.ui.PlayerSheetTopBar
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.components.items.RadioListItem
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.modal.edgeToEdgeDialogProperties
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import com.mskd.flux.utils.Constants
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.chapters
import flux.shared.generated.resources.playback_speed
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerPlaybackSpeedSheet(
    selectedSpeed: Float,
    sendIntent: (PlayerIntent) -> Unit
) {

    FluxDialog(
        title = stringResource(Res.string.playback_speed),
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

            items(Constants.PLAYER.PLAYBACK_SPEEDS) { speed ->

                RadioListItem(
                    text = speed.formatSpeed(),
                    selected = speed == selectedSpeed,
                    onClick = {
                        sendIntent(PlayerIntent.SetPlaybackSpeed(speed = speed))
                        sendIntent(PlayerIntent.ShowSettings(sheet = null))
                    }
                )

            }
        }

    }

}

/** "1x", "0.25x", "1.5x". */
fun Float.formatSpeed(): String = toString().removeSuffix(".0") + "x"

@FluxPreview
@Composable
fun PlayerPlaybackSpeedSheet_Preview() {
    FluxTheme {
        PlayerPlaybackSpeedSheet(selectedSpeed = 1f, sendIntent = {})
    }
}
