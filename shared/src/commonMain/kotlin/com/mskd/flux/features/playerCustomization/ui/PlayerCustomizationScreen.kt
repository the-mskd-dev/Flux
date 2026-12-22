package com.mskd.flux.features.playerCustomization.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mskd.flux.features.playerCustomization.presentation.PlayerCustomizationIntent
import com.mskd.flux.features.playerCustomization.presentation.PlayerCustomizationUiState
import com.mskd.flux.features.playerCustomization.ui.composables.PlayerCustomizationAutoPlaySection
import com.mskd.flux.features.playerCustomization.ui.composables.PlayerCustomizationBehaviorSection
import com.mskd.flux.features.playerCustomization.ui.composables.PlayerCustomizationControlsSection
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.scaffoldPadding
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.player
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerCustomizationContent(
    state: PlayerCustomizationUiState,
    sendIntent: (PlayerCustomizationIntent) -> Unit
) {

    FluxScaffold(
        title = stringResource(Res.string.player),
        onBackTap = { sendIntent(PlayerCustomizationIntent.OnBackTap) }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .scaffoldPadding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            PlayerCustomizationControlsSection(
                state = state,
                sendIntent = sendIntent
            )

            PlayerCustomizationBehaviorSection(
                state = state,
                sendIntent = sendIntent
            )

            PlayerCustomizationAutoPlaySection(
                state = state,
                sendIntent = sendIntent
            )

        }

    }

}

@FluxPreview
@Composable
fun PlayerCustomizationContent_Preview() {
    FluxThemePreview {
        PlayerCustomizationContent(
            state = PlayerCustomizationUiState(),
            sendIntent = {}
        )
    }
}
