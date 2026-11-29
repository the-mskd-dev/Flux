package com.mskd.flux.features.identification.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.features.identification.domain.model.IdentificationSource
import com.mskd.flux.features.identification.presentation.IdentificationEvent
import com.mskd.flux.features.identification.presentation.IdentificationIntent
import com.mskd.flux.features.identification.presentation.IdentificationUiState
import com.mskd.flux.features.identification.presentation.IdentificationViewModel
import com.mskd.flux.features.identification.ui.composables.IdentificationResults
import com.mskd.flux.features.identification.ui.composables.IdentificationSearchField
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.identification_failed
import flux.shared.generated.resources.identification_select_data
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Lists the TMDB results for [source]: choosing one performs a Manual identification. */
@Composable
fun IdentificationDialog(
    source: IdentificationSource,
    onDismiss: () -> Unit,
    onIdentified: (artworkId: Long, type: ContentType) -> Unit,
    viewModel: IdentificationViewModel = koinViewModel(
        key = "identification_${source.key}",
        parameters = { parametersOf(source) },
    ),
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.event.collect { event ->
            when (event) {
                is IdentificationEvent.Identified -> onIdentified(event.artworkId, event.type)
            }
        }
    }

    FluxDialog(
        title = stringResource(Res.string.identification_select_data),
        onDismiss = { if (!uiState.isIdentifying) onDismiss() },
        scrollable = false,
        content = {
            IdentificationDialogContent(
                uiState = uiState,
                sendIntent = viewModel::handleIntent,
            )
        },
    )

}

@Composable
private fun IdentificationDialogContent(
    uiState: IdentificationUiState,
    sendIntent: (IdentificationIntent) -> Unit,
) {

    Column(verticalArrangement = Arrangement.spacedBy(Design.Space.medium)) {

        IdentificationSearchField(
            query = uiState.query,
            enabled = !uiState.isIdentifying,
            onQueryChange = { sendIntent(IdentificationIntent.UpdateQuery(it)) },
            onSearch = { sendIntent(IdentificationIntent.Search) },
        )

        if (uiState.identificationFailed) {
            IdentificationFailedLabel()
        }

        IdentificationResults(
            results = uiState.results,
            isIdentifying = uiState.isIdentifying,
            onRetry = { sendIntent(IdentificationIntent.Search) },
            onSelect = { sendIntent(IdentificationIntent.Select(it)) },
        )

    }

}

@Composable
private fun IdentificationFailedLabel() {

    Text.Content.Label(
        text = stringResource(Res.string.identification_failed),
        color = MaterialTheme.colorScheme.error,
    )

}
