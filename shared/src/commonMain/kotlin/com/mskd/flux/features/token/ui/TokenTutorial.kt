package com.mskd.flux.features.token.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import com.mskd.flux.features.token.domain.model.TokenMessage
import com.mskd.flux.features.token.presentation.TokenIntent
import com.mskd.flux.features.token.presentation.TokenUiState
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.text.buildLinkedString
import com.mskd.flux.utils.Constants
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.api_token
import flux.shared.generated.resources.log_in
import flux.shared.generated.resources.sign_up
import flux.shared.generated.resources.token_error
import flux.shared.generated.resources.token_tutorial_step_1
import flux.shared.generated.resources.token_tutorial_step_2
import flux.shared.generated.resources.token_validated
import org.jetbrains.compose.resources.stringResource

@Composable
fun TokenTutorial(
    state: TokenUiState,
    sendIntent: (TokenIntent) -> Unit
) {

    val density = LocalDensity.current
    val style = Text.Style.contentBody()
    val numberSize = with(density) {style.fontSize.toDp() * 1.5f }

    FluxBox(
        background = MaterialTheme.colorScheme.primaryContainer
    ) {

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Design.Space.large),
            horizontalAlignment = Alignment.Start
        ) {


            Row(horizontalArrangement = Arrangement.spacedBy(Design.Space.small)) {

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .size(numberSize)
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Text.Content.Body(text = "1")
                }

                Text.Annotated(
                    text = buildLinkedString(
                        template = stringResource(Res.string.token_tutorial_step_1),
                        stringResource(Res.string.log_in) to Constants.TMDB.LOG_IN,
                        stringResource(Res.string.sign_up) to Constants.TMDB.SIGN_UP,
                    )
                )

            }

            Row(horizontalArrangement = Arrangement.spacedBy(Design.Space.small)) {

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .size(numberSize)
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Text.Content.Body(text = "2")
                }

                Text.Annotated(
                    text = buildLinkedString(
                        template = stringResource(Res.string.token_tutorial_step_2),
                        stringResource(Res.string.api_token) to Constants.TMDB.GET_API_TOKEN,
                    )
                )

            }

            Column(verticalArrangement = Arrangement.spacedBy(Design.Space.extraSmall)) {

                TokenInput(
                    token = state.token,
                    isLoading = state.isLoading,
                    sendIntent = sendIntent
                )

                AnimatedVisibility(
                    modifier = Modifier.padding(start = Design.Space.medium),
                    visible = state.message != TokenMessage.None,
                ) {

                    when (state.message) {
                        TokenMessage.Success -> Text.Card.Label(
                            text = stringResource(Res.string.token_validated),
                            color = MaterialTheme.colorScheme.primary
                        )
                        TokenMessage.Error -> Text.Card.Label(
                            text = stringResource(Res.string.token_error),
                            color = MaterialTheme.colorScheme.error
                        )
                        TokenMessage.None -> {}
                    }

                }
            }


        }

    }

}

@Preview
@Composable
fun TokenTutorial_Preview() {
    MaterialTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(Design.Space.medium),
            contentAlignment = Alignment.Center
        ) {
            TokenTutorial(
                state = TokenUiState(
                    token = "azERTyuiOQSdfghJKLmwxCvbn",
                    showBackButton = false,
                    isLoading = false,
                    message = TokenMessage.Success
                ),
                sendIntent = {}
            )
        }
    }
}