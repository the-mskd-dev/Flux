package com.mskd.flux.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.buttons.FluxTextButton
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.oups_an_error_occured
import flux.shared.generated.resources.retry
import org.jetbrains.compose.resources.stringResource

@Composable
fun ErrorScreen(
    modifier: Modifier = Modifier,
    message: String,
    description: String? = null,
    onRetryClick: (() -> Unit)? = null,
    onBackButtonClick: () -> Unit
) {

    FluxScaffold(
        onBackTap = onBackButtonClick,
        title = null
    ) { innerPadding ->

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.Center
        ) {

            Column(
                verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text.Content.Title(
                    modifier = Modifier.fillMaxWidth(),
                    text = message,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text.Content.Body(
                    modifier = Modifier.fillMaxWidth(),
                    text = description,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = .7f)
                )

                if (onRetryClick != null) {
                    FluxTextButton(
                        text = stringResource(Res.string.retry),
                        onClick = onRetryClick
                    )
                }

            }

        }

    }

}

@FluxPreview
@Composable
fun ErrorScreen_preview() {
    FluxThemePreview {
        ErrorScreen(
            message = stringResource(Res.string.oups_an_error_occured),
            description = "Error description",
            onBackButtonClick = {}
        )
    }
}