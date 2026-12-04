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
import com.mskd.flux.core.model.player.PlayerTrack
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.features.player.ui.PlayerSheetTopBar
import com.mskd.flux.mockups.PlayerMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.components.items.RadioListItem
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.modal.edgeToEdgeDialogProperties
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.audio_tracks
import flux.shared.generated.resources.by_default
import flux.shared.generated.resources.subtitles
import flux.shared.generated.resources.subtitles_disabled
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerTracksSheet(
    type: PlayerTrack.Type,
    tracks: List<PlayerTrack>,
    selectedAudio: PlayerTrack?,
    selectedSubtitles: PlayerTrack?,
    sendIntent: (PlayerIntent) -> Unit
) {

    val selectedTrack = if (type == PlayerTrack.Type.AUDIO) selectedAudio else selectedSubtitles

    FluxDialog(
        title = stringResource(if (type == PlayerTrack.Type.AUDIO) Res.string.audio_tracks else Res.string.subtitles),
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

            itemsIndexed(tracks.filter { it.type == type }) { index, track ->

                RadioListItem(
                    text = track.label.ifBlank {
                        stringResource(if (track == PlayerTrack.NO_SUBTITLES) Res.string.subtitles_disabled else Res.string.by_default)
                    },
                    selected = track == selectedTrack,
                    onClick = {
                        sendIntent(PlayerIntent.SelectTrack(track = track))
                        sendIntent(PlayerIntent.ShowSettings(sheet = null))
                    }
                )

            }
        }

    }

}

@FluxPreview
@Composable
fun PlayerTracksSheet_Preview() {
    FluxTheme {
        PlayerTracksSheet(
            tracks = PlayerMockups.tracks,
            selectedAudio = PlayerMockups.Audio.japanese,
            selectedSubtitles = PlayerMockups.Subtitles.french,
            type = PlayerTrack.Type.SUBTITLES,
            sendIntent = {}
        )
    }
}