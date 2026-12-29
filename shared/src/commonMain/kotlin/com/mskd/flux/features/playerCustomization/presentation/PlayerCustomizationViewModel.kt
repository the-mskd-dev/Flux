package com.mskd.flux.features.playerCustomization.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mskd.flux.core.model.core.FluxOptionsDialogItem
import com.mskd.flux.core.model.core.FluxOptionsDialogState
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.withFirst
import com.mskd.flux.features.player.presentation.descriptionResource
import com.mskd.flux.features.player.presentation.label
import com.mskd.flux.system.Permission
import com.mskd.flux.system.PermissionsManager
import com.mskd.flux.ui.text.TextProvider
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.auto_play_countdown
import flux.shared.generated.resources.auto_play_countdown_none
import flux.shared.generated.resources.button_forward
import flux.shared.generated.resources.button_rewind
import flux.shared.generated.resources.decoder_mode
import flux.shared.generated.resources.decoder_mode_fallback_note
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

class PlayerCustomizationViewModel(
    private val playerDataStore: PlayerDataStore,
    private val permissionsManager: PermissionsManager,
) : ViewModel() {

    private val _optionsDialogState = MutableStateFlow<FluxOptionsDialogState<*, PlayerCustomizationIntent>?>(null)

    val uiState: StateFlow<PlayerCustomizationUiState> = combine(
        playerDataStore.flow,
        _optionsDialogState,
    ) { player, dialog ->
        PlayerCustomizationUiState(
            rewindValue = player.rewindValue,
            forwardValue = player.forwardValue,
            waveProgress = player.waveProgress,
            useExternalPlayer = player.externalPlayer,
            pipIsEnabled = player.pipIsEnabled,
            autoPlayNextEpisode = player.autoPlayNextEpisode,
            autoPlayCountdown = player.autoPlayCountdown,
            decoderOrder = player.decoderOrder,
            optionsDialog = dialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlayerCustomizationUiState(),
    )

    private val _event = MutableSharedFlow<PlayerCustomizationEvent>()
    val event = _event.asSharedFlow()

    fun handleIntent(intent: PlayerCustomizationIntent) = viewModelScope.launch {
        when (intent) {
            PlayerCustomizationIntent.OnBackTap -> _event.emit(PlayerCustomizationEvent.BackToPreviousScreen)

            PlayerCustomizationIntent.HideDialog -> hideDialog()
            PlayerCustomizationIntent.ShowRewindDialog -> showSecondsDialog(
                titleResId = Res.string.button_rewind,
                currentValue = uiState.value.rewindValue,
                values = listOf(5, 10, 30),
                applyValue = PlayerCustomizationIntent::SetRewindValue,
            )
            PlayerCustomizationIntent.ShowForwardDialog -> showSecondsDialog(
                titleResId = Res.string.button_forward,
                currentValue = uiState.value.forwardValue,
                values = listOf(5, 10, 30),
                applyValue = PlayerCustomizationIntent::SetForwardValue,
            )
            PlayerCustomizationIntent.ShowAutoPlayCountdownDialog -> showSecondsDialog(
                titleResId = Res.string.auto_play_countdown,
                currentValue = uiState.value.autoPlayCountdown,
                values = listOf(0, 5, 10, 15),
                applyValue = PlayerCustomizationIntent::SetAutoPlayCountdown,
            )
            PlayerCustomizationIntent.ShowDecoderModeDialog -> showDecoderModeDialog()

            is PlayerCustomizationIntent.SetRewindValue -> {
                playerDataStore.setRewindValue(intent.value)
                hideDialog()
            }
            is PlayerCustomizationIntent.SetForwardValue -> {
                playerDataStore.setForwardValue(intent.value)
                hideDialog()
            }
            is PlayerCustomizationIntent.SetAutoPlayCountdown -> {
                playerDataStore.setAutoPlayCountdown(intent.seconds)
                hideDialog()
            }
            is PlayerCustomizationIntent.SetDecoderMode -> {
                // Read from the store: the UI state holds the default order while nothing collects it
                val order = playerDataStore.flow.first().decoderOrder
                playerDataStore.setDecoderOrder(order.withFirst(intent.value))
                hideDialog()
            }

            is PlayerCustomizationIntent.OnWaveProgressCheck -> playerDataStore.setWaveProgress(intent.checked)
            is PlayerCustomizationIntent.OnExternalPlayerCheck -> onExternalPlayerCheck(intent.checked)
            is PlayerCustomizationIntent.OnEnablePipCheck -> playerDataStore.setEnablePip(intent.checked)
            is PlayerCustomizationIntent.OnAutoPlayNextEpisodeCheck -> playerDataStore.setAutoPlayNextEpisode(intent.checked)
        }
    }

    private fun hideDialog() {
        _optionsDialogState.update { null }
    }

    private fun showSecondsDialog(
        titleResId: StringResource,
        currentValue: Int,
        values: List<Int>,
        applyValue: (Int) -> PlayerCustomizationIntent,
    ) {
        val dialogState = FluxOptionsDialogState(
            titleResId = titleResId,
            currentValue = currentValue,
            options = values.map { seconds ->
                val label = if (seconds == 0) {
                    TextProvider.Resource(Res.string.auto_play_countdown_none)
                } else {
                    TextProvider.Static("${seconds}sec")
                }
                FluxOptionsDialogItem(value = seconds, label = label)
            },
            applyValue = applyValue,
        )
        _optionsDialogState.update { dialogState }
    }

    private fun showDecoderModeDialog() {
        val dialogState = FluxOptionsDialogState(
            titleResId = Res.string.decoder_mode,
            currentValue = uiState.value.decoderOrder.first(),
            options = DecoderMode.entries.map { mode ->
                FluxOptionsDialogItem(
                    value = mode,
                    label = TextProvider.Static(mode.label),
                    description = TextProvider.Resource(mode.descriptionResource),
                )
            },
            applyValue = PlayerCustomizationIntent::SetDecoderMode,
            note = TextProvider.Resource(Res.string.decoder_mode_fallback_note),
        )
        _optionsDialogState.update { dialogState }
    }

    private suspend fun onExternalPlayerCheck(checked: Boolean) {
        playerDataStore.setExternalPlayer(checked)
        if (checked && !permissionsManager.isGranted(Permission.NOTIFICATIONS)) {
            permissionsManager.request(Permission.NOTIFICATIONS)
        }
    }

}
