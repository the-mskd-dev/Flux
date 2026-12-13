package com.mskd.flux.features.token.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mskd.flux.features.token.domain.model.TokenMessage
import com.mskd.flux.features.token.presentation.TokenEvent
import com.mskd.flux.features.token.presentation.TokenIntent
import com.mskd.flux.features.token.presentation.TokenUiState
import com.mskd.flux.features.token.presentation.TokenViewModel
import com.mskd.flux.navigation.domain.Route
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.components.buttons.FluxTextButton
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.scaffoldPadding
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.skip
import flux.shared.generated.resources.tmdb_api_token
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun TokenScreen(
    onBack: () -> Unit,
    navigate: (Route) -> Unit,
    fromSetup: Boolean,
    canGoBack: Boolean = !fromSetup,
    viewModel: TokenViewModel = koinViewModel(parameters = { parametersOf(fromSetup, canGoBack) })
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.event.collect { event ->
            when (event) {
                TokenEvent.BackToPreviousScreen -> onBack()
                TokenEvent.NavigateToCatalogScreen -> navigate(Route.Catalog)
            }
        }
    }

    BackGesture {
        if (uiState.showBackButton) viewModel.handleIntent(TokenIntent.OnBackTap)
    }

    TokenScreenContent(
        state = uiState,
        sendIntent = viewModel::handleIntent
    )

}

@Composable
fun TokenScreenContent(
    state: TokenUiState,
    sendIntent: (TokenIntent) -> Unit
) {

    FluxScaffold(
        title = stringResource(Res.string.tmdb_api_token),
        onBackTap = { sendIntent(TokenIntent.OnBackTap) },
        showBackButton = state.showBackButton,
        floatingActionButton = {

            AnimatedVisibility(
                visible = state.fromSetup,
                enter = Motion.buttonEnter(),
                exit = Motion.buttonExit()
            ) {

                FluxTextButton(
                    stringResource(Res.string.skip),
                    onClick = { sendIntent(TokenIntent.OnCancelTap) }
                )

            }

        },
        floatingActionButtonPosition = FabPosition.Center
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .scaffoldPadding(
                    innerPadding = innerPadding,
                    horizontal = Design.Space.medium,
                    bottom = if (state.fromSetup) 72.dp else Design.Space.large,
                ),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            TokenTutorial(
                state = state,
                sendIntent = sendIntent
            )

            TokenDescription()

        }

    }

}

@FluxPreview
@Composable
fun TokenScreen_Preview() {
    FluxTheme {
        TokenScreenContent(
            state = TokenUiState(
                token = "azERTyuiOQSdfghJKLmwxCvbn",
                fromSetup = true,
                showBackButton = true,
                isLoading = false,
                message = TokenMessage.Success
            ),
            sendIntent = {},
        )
    }
}
