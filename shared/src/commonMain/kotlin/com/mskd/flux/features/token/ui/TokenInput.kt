package com.mskd.flux.features.token.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.token.presentation.TokenIntent
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.buttons.FluxIconButton
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.token_input
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TokenInput(
    token: String,
    isLoading: Boolean,
    sendIntent: (TokenIntent) -> Unit
) {

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = Modifier
            .widthIn(max = 700.dp)
            .padding(top = Design.Space.large),
        horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextField(
            modifier = Modifier
                .weight(.85f)
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusChanged { focus ->

                    if (focus.isFocused) {
                        scope.launch { bringIntoViewRequester.bringIntoView() }
                    }

                },
            value = token,
            onValueChange = { sendIntent(TokenIntent.SetToken(it)) },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent
            ),
            placeholder = { Text(stringResource(Res.string.token_input)) },
            trailingIcon = {
                if (token.isNotEmpty()) {
                    IconButton(
                        modifier = Modifier.size(18.dp),
                        onClick = { sendIntent(TokenIntent.SetToken("")) },
                        content = { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "clear button") }
                    )
                }
            }
        )

        Crossfade(
            modifier = Modifier
                .height(TextFieldDefaults.MinHeight)
                .weight(.15f),
            targetState = isLoading
        ) { loading ->

            when (loading) {
                true -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator()
                    }
                }
                false -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {

                        FluxIconButton(
                            imageVector = Icons.Default.Check,
                            onClick = {
                                keyboardController?.hide()
                                sendIntent(TokenIntent.SaveToken)
                            },
                            contentDescription = "validate token button"
                        )

                    }
                }
            }

        }

    }

}