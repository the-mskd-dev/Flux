package com.mskd.flux.features.settings.domain.datastore

import com.mskd.flux.core.model.language.Language
import kotlinx.coroutines.flow.Flow

interface SettingsDataStore {

    val flow: Flow<State>

    suspend fun setDataLanguage(language: Language?)

    suspend fun setAutoKeyboard(autoKeyboard: Boolean)

    suspend fun getDataLanguage(): String

    suspend fun setSystemFolders(enabled: Boolean)

    suspend fun setBlurSpoilers(enabled: Boolean)

    data class State(
        val autoKeyboard: Boolean = true,
        val dataLanguage: Language? = null,
        val systemFoldersEnabled: Boolean = true,
        val blurSpoilers: Boolean = false,
    )

}
