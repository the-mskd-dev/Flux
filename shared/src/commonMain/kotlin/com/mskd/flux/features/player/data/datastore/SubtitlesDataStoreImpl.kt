package com.mskd.flux.features.player.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.mskd.flux.features.player.domain.datastore.SubtitlesDataStore
import com.mskd.flux.features.player.domain.model.SubtitleStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class SubtitlesDataStoreImpl(
    private val subtitlesDataStore: DataStore<Preferences>,
) : SubtitlesDataStore {

    object Keys {
        val SUBTITLE_SIZE_PERCENT = intPreferencesKey("subtitle_size_percent")
        val SUBTITLE_BACKGROUND_OPACITY_PERCENT = intPreferencesKey("subtitle_background_opacity_percent")
    }

    override val flow: Flow<SubtitleStyle> = subtitlesDataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences ->
            val sizePercent = preferences[Keys.SUBTITLE_SIZE_PERCENT]
                ?.let(SubtitleStyle::clampSizePercent)
                ?: SubtitleStyle.DEFAULT_SIZE_PERCENT
            val backgroundOpacityPercent = preferences[Keys.SUBTITLE_BACKGROUND_OPACITY_PERCENT]
                ?.let(SubtitleStyle::clampBackgroundOpacityPercent)
                ?: SubtitleStyle.DEFAULT_BACKGROUND_OPACITY_PERCENT

            SubtitleStyle(
                sizePercent = sizePercent,
                backgroundOpacityPercent = backgroundOpacityPercent,
            )
        }

    override suspend fun setSizePercent(sizePercent: Int) {
        subtitlesDataStore.edit { preferences ->
            preferences[Keys.SUBTITLE_SIZE_PERCENT] = SubtitleStyle.clampSizePercent(sizePercent)
        }
    }

    override suspend fun setBackgroundOpacityPercent(opacityPercent: Int) {
        subtitlesDataStore.edit { preferences ->
            preferences[Keys.SUBTITLE_BACKGROUND_OPACITY_PERCENT] =
                SubtitleStyle.clampBackgroundOpacityPercent(opacityPercent)
        }
    }

    override suspend fun reset() {
        subtitlesDataStore.edit { preferences ->
            preferences.remove(Keys.SUBTITLE_SIZE_PERCENT)
            preferences.remove(Keys.SUBTITLE_BACKGROUND_OPACITY_PERCENT)
        }
    }

}
