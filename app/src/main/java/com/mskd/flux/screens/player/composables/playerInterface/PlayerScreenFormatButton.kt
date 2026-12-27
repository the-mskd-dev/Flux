package com.mskd.flux.screens.player.composables.playerInterface

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.buttons.SmallButton
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_screen_format
import org.jetbrains.compose.resources.painterResource

@Composable
fun PlayerScreenFormatButton(
    modifier: Modifier,
    enabled: Boolean,
    sendIntent: (PlayerIntent) -> Unit
) {

    SmallButton(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.End))
            .padding(horizontal = Design.Space.medium),
        onClick = { sendIntent(PlayerIntent.CycleScreenFormat) },
        enabled = enabled,
        painter = painterResource(Res.drawable.ic_screen_format),
        contentDescription = "Screen format"
    )

}
