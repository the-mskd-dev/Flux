package com.mskd.flux.screens.player.composables.playerInterface

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.ui.components.buttons.SmallButton
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_screen_format
import org.jetbrains.compose.resources.painterResource

@Composable
fun PlayerScreenFormatButton(
    modifier: Modifier = Modifier,
    enabled: Boolean,
    sendIntent: (PlayerIntent) -> Unit
) {

    SmallButton(
        modifier = modifier,
        onClick = { sendIntent(PlayerIntent.CycleScreenFormat) },
        enabled = enabled,
        painter = painterResource(Res.drawable.ic_screen_format),
        contentDescription = "Screen format"
    )

}
