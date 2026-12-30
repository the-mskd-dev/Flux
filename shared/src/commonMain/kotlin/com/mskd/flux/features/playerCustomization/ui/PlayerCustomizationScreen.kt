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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mskd.flux.features.playerCustomization.presentation.PlayerCustomizationEvent
import com.mskd.flux.features.playerCustomization.presentation.PlayerCustomizationIntent
import com.mskd.flux.features.playerCustomization.presentation.PlayerCustomizationUiState
import com.mskd.flux.features.playerCustomization.presentation.PlayerCustomizationViewModel
import com.mskd.flux.features.playerCustomization.ui.composables.DecoderOrderDialog
import com.mskd.flux.features.playerCustomization.ui.composables.PlayerCustomizationAutoPlaySection
import com.mskd.flux.features.playerCustomization.ui.composables.PlayerCustomizationBehaviorSection
import com.mskd.flux.features.playerCustomization.ui.composables.PlayerCustomizationControlsSection
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.modal.dialog.FluxOptionsDialog
import com.mskd.flux.ui.scaffoldPadding
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.player
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlayerCustomizationScreen(
    onBack: () -> Unit,
    viewModel: PlayerCustomizationViewModel = koinViewModel()
) {

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.event.collect { event ->
            when (event) {
                PlayerCustomizationEvent.BackToPreviousScreen -> onBack()
            }
        }
    }

    PlayerCustomizationContent(
        state = state,
        sendIntent = viewModel::handleIntent
    )

    state.optionsDialog?.let { dialog ->
        FluxOptionsDialog(
            state = dialog,
            onValidate = { viewModel.handleIntent(it) },
            onDismiss = { viewModel.handleIntent(PlayerCustomizationIntent.HideDialog) }
        )
    }

    if (state.isDecoderOrderDialogVisible) {
        DecoderOrderDialog(
            order = state.decoderOrder,
            onValidate = { viewModel.handleIntent(PlayerCustomizationIntent.SetDecoderOrder(it)) },
            onDismiss = { viewModel.handleIntent(PlayerCustomizationIntent.HideDialog) }
        )
    }

}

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
