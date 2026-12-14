package com.mskd.flux.features.customization.ui.composables

import androidx.compose.runtime.Composable
import com.mskd.flux.features.customization.presentation.CustomizationIntent
import com.mskd.flux.features.customization.presentation.CustomizationUiState
import com.mskd.flux.features.settings.ui.composables.SettingsItem
import com.mskd.flux.features.settings.ui.composables.SettingsSection
import com.mskd.flux.features.settings.ui.composables.SettingsSwitch
import com.mskd.flux.ui.UiCommon
import com.mskd.flux.ui.motion.LocalSystemReducedMotion
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.accent_color
import flux.shared.generated.resources.accent_color_desc
import flux.shared.generated.resources.app_theme
import flux.shared.generated.resources.corners
import flux.shared.generated.resources.corners_desc
import flux.shared.generated.resources.items
import flux.shared.generated.resources.items_per_row
import flux.shared.generated.resources.navigation_style
import flux.shared.generated.resources.old_blurred_header
import flux.shared.generated.resources.reduce_animations
import flux.shared.generated.resources.reduce_animations_desc
import flux.shared.generated.resources.reduce_animations_system_desc
import flux.shared.generated.resources.seasons_per_row
import flux.shared.generated.resources.wave_progress
import org.jetbrains.compose.resources.stringResource

@Composable
fun CustomizationThemeSection(
    state: CustomizationUiState,
    sendIntent: (CustomizationIntent) -> Unit
) {

    SettingsSection { _, _ ->

        SettingsItem(
            text = stringResource(Res.string.accent_color),
            subText = stringResource(UiCommon.AccentColors.findColor(state.color)?.stringResId ?: Res.string.accent_color_desc),
            onClick = { sendIntent(CustomizationIntent.ShowColorDialog) }
        )

        SettingsItem(
            text = stringResource(Res.string.app_theme),
            subText = stringResource(state.uiTheme.stringResource),
            onClick = { sendIntent(CustomizationIntent.ShowThemeDialog) }
        )

    }

}

@Composable
fun CustomizationGlobalSection(
    state: CustomizationUiState,
    sendIntent: (CustomizationIntent) -> Unit
) {

    SettingsSection { _, _ ->

        SettingsItem(
            text = stringResource(Res.string.items_per_row),
            subText = stringResource(Res.string.items, state.itemsPerRow),
            onClick = { sendIntent(CustomizationIntent.ShowItemsPerRowDialog) }
        )

        SettingsItem(
            text = stringResource(Res.string.seasons_per_row),
            subText = stringResource(Res.string.items, state.seasonsPerRow),
            onClick = { sendIntent(CustomizationIntent.ShowSeasonsPerRowDialog) }
        )

        SettingsItem(
            text = stringResource(Res.string.corners),
            subText = stringResource(Res.string.corners_desc),
            onClick = { sendIntent(CustomizationIntent.ShowItemsCornerDialog) }
        )

        SettingsItem(
            text = stringResource(Res.string.navigation_style),
            subText = state.navigationStyle.description.resolve(),
            onClick = { sendIntent(CustomizationIntent.ShowNavigationStyleDialog) }
        )

        val isSystemReducedMotion = LocalSystemReducedMotion.current
        SettingsSwitch(
            text = stringResource(Res.string.reduce_animations),
            subText = stringResource(
                if (isSystemReducedMotion) Res.string.reduce_animations_system_desc
                else Res.string.reduce_animations_desc
            ),
            checked = state.reduceAnimations || isSystemReducedMotion,
            enabled = !isSystemReducedMotion,
            onCheckedChange = { sendIntent(CustomizationIntent.OnReduceAnimationsCheck(it)) },
        )

    }

}

@Composable
fun CustomizationArtworkSection(
    state: CustomizationUiState,
    sendIntent: (CustomizationIntent) -> Unit
) {

    SettingsSection { _, _ ->

        SettingsSwitch(
            text = stringResource(Res.string.old_blurred_header),
            checked = state.oldBlurredHeader,
            onCheckedChange = { sendIntent(CustomizationIntent.OnOldBlurredHeaderCheck(it)) },
        )

    }

}

@Composable
fun CustomizationPlayerSection(
    state: CustomizationUiState,
    sendIntent: (CustomizationIntent) -> Unit
) {

    SettingsSection { _, _ ->

        SettingsSwitch(
            text = stringResource(Res.string.wave_progress),
            checked = state.waveProgress,
            onCheckedChange = { sendIntent(CustomizationIntent.OnWaveProgressCheck(it)) },
        )

    }

}