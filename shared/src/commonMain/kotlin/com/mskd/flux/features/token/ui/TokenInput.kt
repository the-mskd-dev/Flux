package com.mskd.flux.features.token.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.token.presentation.TokenIntent
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.buttons.FluxIconButton
import com.mskd.flux.ui.components.buttons.SmallButton
import com.mskd.flux.ui.components.containers.ExpressiveRow
import com.mskd.flux.ui.motion.expressivePress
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

    ExpressiveRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
        verticalAlignment = Alignment.CenterVertically
    ) {

        val [field, button] = createRefs()

        TextField(
            modifier = Modifier
                .expressivePress(pressedScale = .9f)
                .expressiveSideBounce(ref = field)
                .weight(1f)
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusChanged { focus ->

                    if (focus.isFocused) {
                        scope.launch { bringIntoViewRequester.bringIntoView() }
                    }

                },
            value = token,
            onValueChange = { sendIntent(TokenIntent.SetToken(it)) },
            singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = MaterialTheme.colorScheme.background,
                unfocusedIndicatorColor = MaterialTheme.colorScheme.background,
                disabledIndicatorColor = MaterialTheme.colorScheme.background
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

        FloatingActionButton(
            modifier = Modifier
                .expressivePress(pressedScale = .9f)
                .expressiveSideBounce(ref = button, left = field),
            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            onClick = {
                if (isLoading) return@FloatingActionButton
                keyboardController?.hide()
                sendIntent(TokenIntent.SaveToken)
            },
        ) {
            if (isLoading) {
                LoadingIndicator(color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "validate token button"
                )
            }
        }

    }

}

@Preview
@Composable
fun TokenInput_Preview() {
    MaterialTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(Design.Space.medium),
            contentAlignment = Alignment.Center
        ) {
            TokenInput(
                token = "TOKEN",
                isLoading = false,
                sendIntent = {},
            )
        }
    }
}