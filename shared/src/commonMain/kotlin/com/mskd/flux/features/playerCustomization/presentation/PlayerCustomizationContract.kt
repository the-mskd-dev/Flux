package com.mskd.flux.features.playerCustomization.presentation

import androidx.compose.runtime.Immutable
import com.mskd.flux.core.model.core.FluxOptionsDialogState
import com.mskd.flux.features.player.domain.model.DecoderMode

@Immutable
data class PlayerCustomizationUiState(
    val rewindValue: Int = 10,
    val forwardValue: Int = 10,
    val waveProgress: Boolean = true,
    val useExternalPlayer: Boolean = false,
    val pipIsEnabled: Boolean = true,
    val autoPlayNextEpisode: Boolean = true,
    val autoPlayCountdown: Int = 10,
    val decoderOrder: List<DecoderMode> = DecoderMode.entries,
    val optionsDialog: FluxOptionsDialogState<*, PlayerCustomizationIntent>? = null,
    val isDecoderOrderDialogVisible: Boolean = false
)

sealed interface PlayerCustomizationIntent {
    data object OnBackTap : PlayerCustomizationIntent

    data object HideDialog : PlayerCustomizationIntent
    data object ShowRewindDialog : PlayerCustomizationIntent
    data object ShowForwardDialog : PlayerCustomizationIntent
    data object ShowAutoPlayCountdownDialog : PlayerCustomizationIntent
    data object ShowDecoderOrderDialog : PlayerCustomizationIntent

    data class SetRewindValue(val value: Int) : PlayerCustomizationIntent
    data class SetForwardValue(val value: Int) : PlayerCustomizationIntent
    data class SetAutoPlayCountdown(val seconds: Int) : PlayerCustomizationIntent
    data class SetDecoderOrder(val value: List<DecoderMode>) : PlayerCustomizationIntent

    data class OnWaveProgressCheck(val checked: Boolean) : PlayerCustomizationIntent
    data class OnExternalPlayerCheck(val checked: Boolean) : PlayerCustomizationIntent
    data class OnEnablePipCheck(val checked: Boolean) : PlayerCustomizationIntent
    data class OnAutoPlayNextEpisodeCheck(val checked: Boolean) : PlayerCustomizationIntent
}

sealed interface PlayerCustomizationEvent {
    data object BackToPreviousScreen : PlayerCustomizationEvent
}
