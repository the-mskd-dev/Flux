package com.mskd.flux.features.customization.domain.datastore

import com.mskd.flux.features.customization.domain.model.NavigationStyle
import com.mskd.flux.ui.UiCommon
import kotlinx.coroutines.flow.Flow

interface CustomizationDataStore {

    val flow: Flow<State>

    suspend fun setUiTheme(theme: UiCommon.THEME)

    suspend fun setColor(color: Int?)

    suspend fun setWaveProgress(waveProgress: Boolean)
    suspend fun setOldBlurredHeader(blurred: Boolean)

    suspend fun setItemsPerRow(count: Int)
    suspend fun setItemsCorners(corners: Int)
    suspend fun setSeasonsPerRow(count: Int)
    suspend fun setNavigationStyle(style: NavigationStyle)
    suspend fun setReduceAnimations(reduceAnimations: Boolean)

    data class State(
        val uiTheme: UiCommon.THEME = UiCommon.THEME.SYSTEM,
        val color: Int? = null,
        val waveProgress: Boolean = true,
        val oldBlurredHeader: Boolean = false,
        val itemsPerRow: Int = 3,
        val itemsCorners: Int = 24,
        val seasonsPerRow: Int = 3,
        val navigationStyle: NavigationStyle = NavigationStyle.PILL,
        val reduceAnimations: Boolean = false
    )

}