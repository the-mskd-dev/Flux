package com.mskd.flux.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mskd.flux.core.datastore.domain.UserDataStore
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.features.settings.domain.datastore.SettingsDataStore
import com.mskd.flux.features.token.domain.datastore.TokenDataStore
import com.mskd.flux.navigation.domain.Route
import com.mskd.flux.report.CrashKey
import com.mskd.flux.report.CrashLogger
import com.mskd.flux.system.Permission
import com.mskd.flux.system.PermissionsManager
import com.mskd.flux.system.systemLanguage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(
    private val settingsDataStore: SettingsDataStore,
    private val customizationDataStore: CustomizationDataStore,
    private val playerDataStore: PlayerDataStore,
    private val tokenDataStore: TokenDataStore,
    private val userDataStore: UserDataStore,
    private val crashLogger: CrashLogger,
    private val permissionsManager: PermissionsManager,
) : ViewModel() {

    private val _settings = MutableStateFlow(SettingsDataStore.State())
    val settings = _settings.asStateFlow()

    private val _customization = MutableStateFlow(CustomizationDataStore.State())
    val customization = _customization.asStateFlow()

    private val _player = MutableStateFlow(PlayerDataStore.State())
    val player = _player.asStateFlow()

    private val _startingScreen = MutableStateFlow<Route?>(null)
    val startingScreen = _startingScreen.asStateFlow()

    init {

        viewModelScope.launch {
            settingsDataStore.flow.collect { preferences ->
                _settings.update { preferences }

                // Change report values
                crashLogger.addCustomData(key = CrashKey.SYSTEM_FOLDERS, value = preferences.systemFoldersEnabled.toString())
                crashLogger.addCustomData(key = CrashKey.DATA_LANGUAGE, value = (preferences.dataLanguage?.toString() ?: systemLanguage()))

            }

        }

        viewModelScope.launch {
            playerDataStore.flow.collect { preferences ->
                _player.update { preferences }
                crashLogger.addCustomData(key = CrashKey.EXTERNAL_PLAYER, value = preferences.externalPlayer.toString())
            }
        }

        val customizationLoaded = CompletableDeferred<Unit>()

        viewModelScope.launch {
            try {
                customizationDataStore.flow.collect { preferences ->
                    _customization.update { preferences }
                    customizationLoaded.complete(Unit)
                }
            } finally {
                customizationLoaded.complete(Unit)
            }
        }

        viewModelScope.launch {
            tokenDataStore.flow.collect { token ->
                crashLogger.addCustomData(key = CrashKey.HAS_TOKEN, value = token.isNotBlank().toString())
            }
        }

        viewModelScope.launch {
            val versionCode = userDataStore.flow.first().versionCode
            val initialRoute = when {
                versionCode < 0 -> Route.Setup
                withContext(Dispatchers.IO) { tokenDataStore.tokenRequested } -> Route.Token(fromSetup = true)
                else -> Route.Catalog
            }
            customizationLoaded.await()
            _startingScreen.value = initialRoute
        }

    }

    fun requestStartupPermissions(): Job = viewModelScope.launch {
        val externalPlayer = playerDataStore.flow.first().externalPlayer
        if (externalPlayer && !permissionsManager.isGranted(Permission.NOTIFICATIONS)) {
            permissionsManager.request(Permission.NOTIFICATIONS)
        }
    }

    fun disableSystemFoldersIfNeeded() = viewModelScope.launch {
        if (!permissionsManager.isGranted(Permission.STORAGE))
            settingsDataStore.setSystemFolders(enabled = false)
    }

}