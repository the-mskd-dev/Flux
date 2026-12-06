package com.mskd.flux.features.unknown.ui.composables

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mskd.flux.features.unknown.presentation.UnknownIntent
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.FluxIcon
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.motion.expressivePress
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_help
import flux.shared.generated.resources.unknown_info_desc
import flux.shared.generated.resources.unknown_info_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun UnknownInfoCard(
    sendIntent: (UnknownIntent) -> Unit
) {

    FluxBox(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePress()
            .clickable { sendIntent(UnknownIntent.OnInfoTap) },
        background = MaterialTheme.colorScheme.primaryContainer
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Design.Space.medium),
        ) {

            FluxIcon(
                painter = painterResource(Res.drawable.ic_help),
                background = MaterialTheme.colorScheme.primary,
                tint = MaterialTheme.colorScheme.onPrimary,
                contentDescription = "Help icon button"
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Design.Space.extraSmall)
            ) {

                Text.Card.Title(
                    text = stringResource(Res.string.unknown_info_title),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Text.Card.Body(
                    text = stringResource(Res.string.unknown_info_desc),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

            }

        }

    }

}

@Preview
@Composable
fun UnknownInfoCard_Preview() {

    FluxThemePreview {
        Box(modifier = Modifier.padding(Design.Space.medium)) {
            UnknownInfoCard(sendIntent = {})
        }
    }

}