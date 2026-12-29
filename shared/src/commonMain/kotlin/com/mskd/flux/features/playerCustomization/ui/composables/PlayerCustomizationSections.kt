package com.mskd.flux.features.playerCustomization.ui.composables

import androidx.compose.runtime.Composable
import com.mskd.flux.features.player.presentation.label
import com.mskd.flux.features.playerCustomization.presentation.PlayerCustomizationIntent
import com.mskd.flux.features.playerCustomization.presentation.PlayerCustomizationUiState
import com.mskd.flux.features.settings.ui.composables.SettingsItem
import com.mskd.flux.features.settings.ui.composables.SettingsSection
import com.mskd.flux.features.settings.ui.composables.SettingsSwitch
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.auto_play_countdown
import flux.shared.generated.resources.auto_play_countdown_none
import flux.shared.generated.resources.auto_play_next_episode
import flux.shared.generated.resources.auto_play_next_episode_desc
import flux.shared.generated.resources.button_forward
import flux.shared.generated.resources.button_rewind
import flux.shared.generated.resources.decoder_order
import flux.shared.generated.resources.external_player
import flux.shared.generated.resources.picture_in_picture
import flux.shared.generated.resources.watch_on_external_player
import flux.shared.generated.resources.wave_progress
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerCustomizationControlsSection(
    state: PlayerCustomizationUiState,
    sendIntent: (PlayerCustomizationIntent) -> Unit
) {

    SettingsSection { _, _ ->

        SettingsItem(
            text = stringResource(Res.string.button_rewind),
            subText = "${state.rewindValue}sec",
            onClick = { sendIntent(PlayerCustomizationIntent.ShowRewindDialog) }
        )

        SettingsItem(
            text = stringResource(Res.string.button_forward),
            subText = "${state.forwardValue}sec",
            onClick = { sendIntent(PlayerCustomizationIntent.ShowForwardDialog) }
        )

        SettingsSwitch(
            text = stringResource(Res.string.wave_progress),
            checked = state.waveProgress,
            onCheckedChange = { sendIntent(PlayerCustomizationIntent.OnWaveProgressCheck(it)) }
        )

    }

}

@Composable
fun PlayerCustomizationBehaviorSection(
    state: PlayerCustomizationUiState,
    sendIntent: (PlayerCustomizationIntent) -> Unit
) {

    SettingsSection { _, _ ->

        SettingsSwitch(
            text = stringResource(Res.string.external_player),
            subText = stringResource(Res.string.watch_on_external_player),
            checked = state.useExternalPlayer,
            onCheckedChange = { sendIntent(PlayerCustomizationIntent.OnExternalPlayerCheck(it)) }
        )

        SettingsSwitch(
            text = stringResource(Res.string.picture_in_picture),
            checked = state.pipIsEnabled,
            onCheckedChange = { sendIntent(PlayerCustomizationIntent.OnEnablePipCheck(it)) }
        )

        SettingsItem(
            text = stringResource(Res.string.decoder_order),
            subText = state.decoderOrder.joinToString(" → ") { it.label },
            onClick = { sendIntent(PlayerCustomizationIntent.ShowDecoderOrderDialog) }
        )

    }

}

@Composable
fun PlayerCustomizationAutoPlaySection(
    state: PlayerCustomizationUiState,
    sendIntent: (PlayerCustomizationIntent) -> Unit
) {

    SettingsSection { _, _ ->

        SettingsSwitch(
            text = stringResource(Res.string.auto_play_next_episode),
            subText = stringResource(Res.string.auto_play_next_episode_desc),
            checked = state.autoPlayNextEpisode,
            onCheckedChange = { sendIntent(PlayerCustomizationIntent.OnAutoPlayNextEpisodeCheck(it)) }
        )

        if (state.autoPlayNextEpisode) {
            val countdownText = if (state.autoPlayCountdown == 0) {
                stringResource(Res.string.auto_play_countdown_none)
            } else {
                "${state.autoPlayCountdown}sec"
            }
            SettingsItem(
                text = stringResource(Res.string.auto_play_countdown),
                subText = countdownText,
                onClick = { sendIntent(PlayerCustomizationIntent.ShowAutoPlayCountdownDialog) }
            )
        }

    }

}
