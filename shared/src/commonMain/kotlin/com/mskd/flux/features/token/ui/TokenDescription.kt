package com.mskd.flux.features.token.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.text.buildLinkedString
import com.mskd.flux.utils.Constants
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.tmdb
import flux.shared.generated.resources.token_desc_1
import flux.shared.generated.resources.token_desc_2
import flux.shared.generated.resources.token_desc_3
import org.jetbrains.compose.resources.stringResource

@Composable
fun TokenDescription() {

    FluxBox {

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Design.Space.large),
            horizontalAlignment = Alignment.Start
        ) {

            Text.Annotated(
                text = buildLinkedString(
                    template = stringResource(Res.string.token_desc_1),
                    stringResource(Res.string.tmdb) to Constants.TMDB.WEBSITE
                ),
            )

            Text.Content.Body(
                text = stringResource(Res.string.token_desc_2)
            )

            Text.Content.Body(
                text = stringResource(Res.string.token_desc_3)
            )

        }

    }

}

@Preview
@Composable
fun TokenDescription_Preview() {
    MaterialTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(Design.Space.medium),
            contentAlignment = Alignment.Center
        ) {
            TokenDescription()
        }

    }
}