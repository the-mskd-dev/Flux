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
import com.mskd.flux.system.UrlLauncher
import com.mskd.flux.system.languageDisplayName
import com.mskd.flux.ui.text.TextProvider
import flux.shared.generated.resources.Res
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
            blurSpoilers = base.settings.blurSpoilers,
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
            SettingsIntent.OnPlayerCustomizationClick -> _event.emit(SettingsEvent.NavigateToPlayerCustomizationScreen)
            SettingsIntent.OnSourcesTap -> _event.emit(SettingsEvent.NavigateToSourcesScreen)

            // Dialogs
            SettingsIntent.HideDialog -> hideDialog()
            SettingsIntent.ShowLanguageDialog -> showLanguageDialog()
            is SettingsIntent.ShowSettingsDialog -> showSettingsDialog(dialog = intent.dialog)

            // Setters
            is SettingsIntent.SetLanguageValue -> setLanguageValue(intent.value)

            // Others
            SettingsIntent.ProceedFullSync -> proceedFullSync()
            is SettingsIntent.OnAutoKeyboardCheck -> onAutoKeyboardCheck(value = intent.checked)
            is SettingsIntent.OnBlurSpoilersCheck -> settingsDataStore.setBlurSpoilers(intent.checked)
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