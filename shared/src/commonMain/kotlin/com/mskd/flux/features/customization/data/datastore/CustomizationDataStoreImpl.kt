package com.mskd.flux.features.customization.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.features.customization.domain.model.NavigationStyle
import com.mskd.flux.ui.UiCommon
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class CustomizationDataStoreImpl(
    val customizationDataStore: DataStore<Preferences>
) : CustomizationDataStore {

    object Keys {
        val UI_THEME = stringPreferencesKey("ui_theme")
        val COLOR = intPreferencesKey("color")
        val WAVE_PROGRESS = booleanPreferencesKey("wave_progress")
        val OLD_BLURRED_HEADER = booleanPreferencesKey("old_blurred_header")
        val ITEMS_PER_ROW = intPreferencesKey("items_per_row")
        val ITEMS_CORNERS = intPreferencesKey("items_corners")
        val SEASONS_PER_ROW = intPreferencesKey("seasons_per_row")
        val NAVIGATION_STYLE = intPreferencesKey("navigation_style")
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
    }

    override val flow: Flow<CustomizationDataStore.State> = customizationDataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences ->

            val uiTheme = preferences[Keys.UI_THEME]?.let { UiCommon.THEME.valueOf(it) } ?: UiCommon.THEME.SYSTEM
            val color = preferences[Keys.COLOR]
            val waveProgress = preferences[Keys.WAVE_PROGRESS] ?: true
            val oldBlurredHeader = preferences[Keys.OLD_BLURRED_HEADER] ?: false
            val itemsPerRow = preferences[Keys.ITEMS_PER_ROW] ?: 3
            val itemsCorners = preferences[Keys.ITEMS_CORNERS] ?: 24
            val seasonsPerRow = preferences[Keys.SEASONS_PER_ROW] ?: 3
            val navigationStyle = preferences[Keys.NAVIGATION_STYLE]?.let { NavigationStyle.fromOrdinal(it) } ?: NavigationStyle.PILL
            val reduceAnimations = preferences[Keys.REDUCE_ANIMATIONS] ?: false

            CustomizationDataStore.State(
                uiTheme = uiTheme,
                color = color,
                waveProgress = waveProgress,
                oldBlurredHeader = oldBlurredHeader,
                itemsPerRow = itemsPerRow,
                itemsCorners = itemsCorners,
                seasonsPerRow = seasonsPerRow,
                navigationStyle = navigationStyle,
                reduceAnimations = reduceAnimations
            )
        }

    override suspend fun setUiTheme(theme: UiCommon.THEME) {
        customizationDataStore.edit { preferences ->
            preferences[Keys.UI_THEME] = theme.toString()
        }
    }

    override suspend fun setColor(color: Int?) {
        customizationDataStore.edit { preferences ->
            if (color == null)
                preferences.remove(Keys.COLOR)
            else
                preferences[Keys.COLOR] = color
        }
    }

    override suspend fun setWaveProgress(waveProgress: Boolean) {
        customizationDataStore.edit { preferences ->
            preferences[Keys.WAVE_PROGRESS] = waveProgress
        }
    }

    override suspend fun setOldBlurredHeader(blurred: Boolean) {
        customizationDataStore.edit { preferences ->
            preferences[Keys.OLD_BLURRED_HEADER] = blurred
        }
    }

    override suspend fun setItemsPerRow(count: Int) {
        customizationDataStore.edit { preferences ->
            preferences[Keys.ITEMS_PER_ROW] = count
        }
    }

    override suspend fun setItemsCorners(corners: Int) {
        customizationDataStore.edit { preferences ->
            preferences[Keys.ITEMS_CORNERS] = corners
        }
    }

    override suspend fun setSeasonsPerRow(count: Int) {
        customizationDataStore.edit { preferences ->
            preferences[Keys.SEASONS_PER_ROW] = count
        }
    }

    override suspend fun setNavigationStyle(style: NavigationStyle) {
        customizationDataStore.edit { preferences ->
            preferences[Keys.NAVIGATION_STYLE] = style.ordinal
        }
    }

    override suspend fun setReduceAnimations(reduceAnimations: Boolean) {
        customizationDataStore.edit { preferences ->
            preferences[Keys.REDUCE_ANIMATIONS] = reduceAnimations
        }
    }

}