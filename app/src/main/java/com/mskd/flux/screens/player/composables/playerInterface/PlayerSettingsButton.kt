package com.mskd.flux.screens.player.composables.playerInterface

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.ui.components.buttons.SmallButton

@Composable
fun PlayerSettingsButton(
    modifier: Modifier = Modifier,
    enabled: Boolean,
    sendIntent: (PlayerIntent) -> Unit
) {

    SmallButton(
        modifier = modifier,
        onClick = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings)) },
        enabled = enabled,
        imageVector = Icons.Default.Settings,
        contentDescription = "Player settings"
    )

}
