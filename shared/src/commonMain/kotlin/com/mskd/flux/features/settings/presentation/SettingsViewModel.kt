package com.mskd.flux.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mskd.flux.core.model.core.AppInfo
import com.mskd.flux.core.model.core.Flavor
import com.mskd.flux.core.model.core.FluxOptionsDialogItem
import com.mskd.flux.core.model.core.FluxOptionsDialogState
import com.mskd.flux.core.model.language.Language
import com.mskd.flux.features.catalog.domain.model.SyncState
import com.mskd.flux.features.catalog.domain.model.SyncType
import com.mskd.flux.features.catalog.domain.usecase.syncCatalog.SyncCatalogUseCase
import com.mskd.flux.features.privateFolder.domain.datastore.PrivateFolderDataStore
import com.mskd.flux.features.privateFolder.domain.usecase.disablePrivateFolder.DisablePrivateFolderUseCase
import com.mskd.flux.features.privateFolder.domain.usecase.enablePrivateFolder.EnablePrivateFolderUseCase
import com.mskd.flux.features.privateFolder.domain.usecase.setIncludeNsfw.SetIncludeNsfwUseCase
import com.mskd.flux.features.settings.domain.datastore.SettingsDataStore
import com.mskd.flux.features.settings.domain.model.SettingsDialog
import com.mskd.flux.system.EmailLauncher
import com.mskd.flux.system.Permission
import com.mskd.flux.system.PermissionsManager
import com.mskd.flux.system.UrlLauncher
import com.mskd.flux.system.languageDisplayName
import com.mskd.flux.ui.text.TextProvider
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.auto_play_countdown
import flux.shared.generated.resources.auto_play_countdown_none
import flux.shared.generated.resources.button_forward
import flux.shared.generated.resources.button_rewind
import flux.shared.generated.resources.information_language
import flux.shared.generated.resources.system
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appInfo: AppInfo,
    private val settingsDataStore: SettingsDataStore,
    private val privateFolderDataStore: PrivateFolderDataStore,
    private val emailLauncher: EmailLauncher,
    private val urlLauncher: UrlLauncher,
    private val syncCatalogUseCase: SyncCatalogUseCase,
    private val enablePrivateFolderUseCase: EnablePrivateFolderUseCase,
    private val disablePrivateFolderUseCase: DisablePrivateFolderUseCase,
    private val setIncludeNsfwUseCase: SetIncludeNsfwUseCase,
    private val permissionsManager: PermissionsManager,
) : ViewModel() {

    //region Variables

    private val _optionsDialogState = MutableStateFlow<FluxOptionsDialogState<*, SettingsIntent>?>(null)
    private val _settingsDialogState = MutableStateFlow<SettingsDialog?>(null)

    private val _privateFolderPinDialog = MutableStateFlow<PrivateFolderPinDialog?>(null)
    private val _privateFolderPinError = MutableStateFlow(false)

    private val baseState = combine(
        settingsDataStore.flow,
        _optionsDialogState,
        _settingsDialogState,
        syncCatalogUseCase.state
    ) { settings, dialog, settingsDialog, catalog ->
        SettingsBaseState(
            settings = settings,
            optionsDialog = dialog,
            settingsDialog = settingsDialog,
            syncState = catalog
        )
    }

    private val privateFolderState = combine(
        privateFolderDataStore.flow,
        _privateFolderPinDialog,
        _privateFolderPinError
    ) { privateFolder, pinDialog, pinError ->
        PrivateFolderSlice(
            enabled = privateFolder.enabled,
            includeNsfw = privateFolder.includeNsfw,
            pinDialog = pinDialog,
            pinError = pinError
        )
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        baseState,
        privateFolderState
    ) { base, privateFolder ->
        SettingsUiState(
            languageValue = base.settings.dataLanguage?.code,
            rewindValue = base.settings.playerRewindValue,
            forwardValue = base.settings.playerForwardValue,
            useExternalPlayer = base.settings.externalPlayer,
            pipIsEnabled = base.settings.pipIsEnabled,
            blurSpoilers = base.settings.blurSpoilers,
            autoPlayNextEpisode = base.settings.autoPlayNextEpisode,
            autoPlayCountdown = base.settings.autoPlayCountdown,
            autoKeyboard = base.settings.autoKeyboard,
            optionsDialog = base.optionsDialog,
            settingsDialog = base.settingsDialog,
            fullSyncInProgress = (base.syncState as? SyncState.Syncing)?.type == SyncType.FULL,
            privateFolderEnabled = privateFolder.enabled,
            privateFolderIncludeNsfw = privateFolder.includeNsfw,
            privateFolderPinDialog = privateFolder.pinDialog,
            privateFolderPinError = privateFolder.pinError,
            appVersion = appInfo.versionName,
            showPlayStore = appInfo.flavor == Flavor.FOSS
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    private data class SettingsBaseState(
        val settings: SettingsDataStore.State,
        val optionsDialog: FluxOptionsDialogState<*, SettingsIntent>?,
        val settingsDialog: SettingsDialog?,
        val syncState: SyncState
    )

    private data class PrivateFolderSlice(
        val enabled: Boolean,
        val includeNsfw: Boolean,
        val pinDialog: PrivateFolderPinDialog?,
        val pinError: Boolean
    )

    private val _event = MutableSharedFlow<SettingsEvent>()
    val event = _event.asSharedFlow()

    //endregion

    //region Intents

    fun handleIntent(intent: SettingsIntent) = viewModelScope.launch {
        when (intent) {

            // Navigation
            SettingsIntent.OnBackTap -> _event.emit(SettingsEvent.BackToPreviousScreen)
            SettingsIntent.OnTokenTap -> _event.emit(SettingsEvent.NavigateToTokenScreen)
            SettingsIntent.OnAboutTap -> _event.emit(SettingsEvent.NavigateToAboutScreen)
            SettingsIntent.OnHowToTap -> _event.emit(SettingsEvent.NavigateToHowToScreen)
            SettingsIntent.OnCustomizationClick -> _event.emit(SettingsEvent.NavigateToCustomizationScreen)
            SettingsIntent.OnSourcesTap -> _event.emit(SettingsEvent.NavigateToSourcesScreen)

            // Dialogs
            SettingsIntent.HideDialog -> hideDialog()
            SettingsIntent.ShowLanguageDialog -> showLanguageDialog()
            SettingsIntent.ShowRewindDialog -> showRewindDialog()
            SettingsIntent.ShowForwardDialog -> showForwardDialog()
            SettingsIntent.ShowAutoPlayCountdownDialog -> showAutoPlayCountdownDialog()
            is SettingsIntent.ShowSettingsDialog -> showSettingsDialog(dialog = intent.dialog)

            // Setters
            is SettingsIntent.SetLanguageValue -> setLanguageValue(intent.value)
            is SettingsIntent.SetRewindValue -> setRewindValue(intent.value)
            is SettingsIntent.SetForwardValue -> setForwardValue(intent.value)
            is SettingsIntent.SetAutoPlayCountdown -> setAutoPlayCountdown(intent.seconds)

            // Others
            SettingsIntent.ProceedFullSync -> proceedFullSync()
            is SettingsIntent.OnAutoKeyboardCheck -> onAutoKeyboardCheck(value = intent.checked)
            is SettingsIntent.OnExternalPlayerCheck -> onExternalPlayerCheck(value = intent.checked)
            is SettingsIntent.OnEnablePipCheck -> onEnablePipCheck(value = intent.checked)
            is SettingsIntent.OnBlurSpoilersCheck -> settingsDataStore.setBlurSpoilers(intent.checked)
            is SettingsIntent.OnAutoPlayNextEpisodeCheck -> settingsDataStore.setAutoPlayNextEpisode(intent.checked)
            is SettingsIntent.OpenUrl -> urlLauncher.open(url = intent.url)
            SettingsIntent.SendEmail -> emailLauncher.sendEmail()

            // Private folder
            is SettingsIntent.OnPrivateFolderCheck -> onPrivateFolderCheck(checked = intent.checked)
            is SettingsIntent.OnPrivateFolderIncludeNsfwCheck -> setIncludeNsfw(includeNsfw = intent.checked)
            SettingsIntent.ClearPrivateFolderPinError -> clearPrivateFolderPinError()
            is SettingsIntent.SubmitPrivateFolderPin -> submitPrivateFolderPin(pin = intent.pin)
            SettingsIntent.HidePrivateFolderPinDialog -> hidePrivateFolderPinDialog()
        }
    }

    //endregion

    private fun hideDialog() {
        _optionsDialogState.update { null }
    }

    private fun showLanguageDialog() {
        val currentValue = uiState.value.languageValue


        val languages = Language.entries
            .map { it.code to languageDisplayName(it.code) }
            .sortedBy { it.second }


        val dialogState = FluxOptionsDialogState(
            titleResId = Res.string.information_language,
            currentValue = currentValue,
            options = buildList {

                add(FluxOptionsDialogItem(value = null, label = TextProvider.Resource(Res.string.system)))

                languages.forEach {
                    add(FluxOptionsDialogItem(value = it.first, label = TextProvider.Static(it.second)))
                }

            },
            applyValue = { value -> SettingsIntent.SetLanguageValue(value) }
        )

        _optionsDialogState.update { dialogState }

    }

    private suspend fun setLanguageValue(value: String?) {
        settingsDataStore.setDataLanguage(value?.let { Language.fromCode(it) })
        syncCatalogUseCase(type = SyncType.LANGUAGE_CHANGE)
        hideDialog()
    }

    private fun showRewindDialog() {
        val currentValue = uiState.value.rewindValue
        val dialogState = FluxOptionsDialogState(
            titleResId = Res.string.button_rewind,
            currentValue = currentValue,
            options = listOf(
                FluxOptionsDialogItem(value = 5, label = TextProvider.Static("5sec")),
                FluxOptionsDialogItem(value = 10, TextProvider.Static(label = "10sec")),
                FluxOptionsDialogItem(value = 30, label = TextProvider.Static("30sec"))
            ),
            applyValue = { value -> SettingsIntent.SetRewindValue(value) }
        )

        _optionsDialogState.update { dialogState }
    }

    private suspend fun setRewindValue(value: Int) {
        settingsDataStore.setPlayerRewindValue(value)
        hideDialog()
    }

    private fun showForwardDialog() {
        val currentValue = uiState.value.forwardValue
        val dialogState = FluxOptionsDialogState(
            titleResId = Res.string.button_forward,
            currentValue = currentValue,
            options = listOf(
                FluxOptionsDialogItem(value = 5, label = TextProvider.Static("5sec")),
                FluxOptionsDialogItem(value = 10, label = TextProvider.Static("10sec")),
                FluxOptionsDialogItem(value = 30, label = TextProvider.Static("30sec"))
            ),
            applyValue = { value -> SettingsIntent.SetForwardValue(value) }
        )

        _optionsDialogState.update { dialogState }
    }

    private suspend fun setForwardValue(value: Int) {
        settingsDataStore.setPlayerForwardValue(value)
        hideDialog()
    }

    private fun showAutoPlayCountdownDialog() {
        val currentValue = uiState.value.autoPlayCountdown
        val dialogState = FluxOptionsDialogState(
            titleResId = Res.string.auto_play_countdown,
            currentValue = currentValue,
            options = listOf(
                FluxOptionsDialogItem(value = 0, label = TextProvider.Resource(Res.string.auto_play_countdown_none)),
                FluxOptionsDialogItem(value = 5, label = TextProvider.Static("5sec")),
                FluxOptionsDialogItem(value = 10, label = TextProvider.Static("10sec")),
                FluxOptionsDialogItem(value = 15, label = TextProvider.Static("15sec")),
            ),
            applyValue = { seconds -> SettingsIntent.SetAutoPlayCountdown(seconds) }
        )

        _optionsDialogState.update { dialogState }
    }

    private suspend fun setAutoPlayCountdown(seconds: Int) {
        settingsDataStore.setAutoPlayCountdown(seconds)
        hideDialog()
    }

    private suspend fun onExternalPlayerCheck(value: Boolean) {
        settingsDataStore.setExternalPlayer(value)

        if (value) {
            permissionsManager.request(Permission.NOTIFICATIONS)
        }
    }

    private suspend fun onEnablePipCheck(value: Boolean) {
        settingsDataStore.setEnablePip(value)
    }

    private suspend fun onAutoKeyboardCheck(value: Boolean) {
        settingsDataStore.setAutoKeyboard(value)
    }

    private fun proceedFullSync() {
        syncCatalogUseCase(type = SyncType.FULL)
        showSettingsDialog(null)
    }

    private fun showSettingsDialog(dialog: SettingsDialog?) {
        _settingsDialogState.update { dialog }
    }

    //endregion

    //region Private Folder

    private fun onPrivateFolderCheck(checked: Boolean) {
        if (checked)
            showPrivateFolderPinDialog(dialog = PrivateFolderPinDialog.CREATE)
        else
            showPrivateFolderPinDialog(dialog = PrivateFolderPinDialog.VERIFY_TO_DISABLE)
    }

    private fun showPrivateFolderPinDialog(dialog: PrivateFolderPinDialog) {
        _privateFolderPinError.update { false }
        _privateFolderPinDialog.update { dialog }
    }

    private fun clearPrivateFolderPinError() {
        _privateFolderPinError.update { false }
    }

    private suspend fun setIncludeNsfw(includeNsfw: Boolean) {
        setIncludeNsfwUseCase(includeNsfw = includeNsfw)
    }

    private suspend fun submitPrivateFolderPin(pin: String) {
        val dialog = _privateFolderPinDialog.value ?: return

        val pinIsComplete = pin.length == PrivateFolderPinDialog.PIN_LENGTH

        when (dialog) {
            PrivateFolderPinDialog.CREATE -> {
                if (!pinIsComplete) return

                enablePrivateFolderUseCase(pin = pin)
                _event.emit(SettingsEvent.PrivateFolderPinUpdated)
                hidePrivateFolderPinDialog()
            }
            PrivateFolderPinDialog.VERIFY_TO_DISABLE -> {
                if (!pinIsComplete) return

                val pinIsValid = disablePrivateFolderUseCase(pin = pin)
                if (pinIsValid) {
                    _event.emit(SettingsEvent.PrivateFolderPinUpdated)
                    hidePrivateFolderPinDialog()
                } else {
                    _privateFolderPinError.update { true }
                }
            }
        }
    }

    private fun hidePrivateFolderPinDialog() {
        _privateFolderPinDialog.update { null }
        _privateFolderPinError.update { false }
    }

    //endregion

}