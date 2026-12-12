package com.mskd.flux.features.setup.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.setup.presentation.SetupIntent
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.InfoTag
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_folder_custom
import flux.shared.generated.resources.ic_folder_system
import flux.shared.generated.resources.ic_shield
import flux.shared.generated.resources.setup_sources_custom_desc
import flux.shared.generated.resources.setup_sources_custom_title
import flux.shared.generated.resources.setup_sources_default_desc
import flux.shared.generated.resources.setup_sources_default_title
import flux.shared.generated.resources.setup_sources_desc
import flux.shared.generated.resources.setup_sources_privacy
import flux.shared.generated.resources.setup_sources_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SetupSourcesContent(
    systemFoldersEnabled: Boolean,
    sendIntent: (SetupIntent) -> Unit
) {

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
    ) {

        Text.MainTitle(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            text = stringResource(Res.string.setup_sources_title),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text.Content.Body(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.setup_sources_desc),
            color = MaterialTheme.colorScheme.onBackground
        )

        SetupItem(
            title = stringResource(Res.string.setup_sources_default_title),
            description = sourcesAnnotatedString(Res.string.setup_sources_default_desc),
            selected = systemFoldersEnabled,
            onClick = { sendIntent(SetupIntent.EnableSystemFolders(enabled = true)) },
            icon = { color ->
                Icon(
                    painter = painterResource(Res.drawable.ic_folder_system),
                    tint = color,
                    contentDescription = null
                )
            }
        )

        SetupItem(
            title = stringResource(Res.string.setup_sources_custom_title),
            description = AnnotatedString(stringResource(Res.string.setup_sources_custom_desc)),
            selected = !systemFoldersEnabled,
            onClick = { sendIntent(SetupIntent.EnableSystemFolders(enabled = false)) },
            icon = { color ->
                Icon(
                    painter = painterResource(Res.drawable.ic_folder_custom),
                    tint = color,
                    contentDescription = null
                )
            }
        )

        InfoTag(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            painter = painterResource(Res.drawable.ic_shield),
            text = stringResource(Res.string.setup_sources_privacy),
            backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        )

    }

}

@Composable
@Preview
fun SetupSourcesContent_Preview() {
    FluxThemePreview {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Design.Space.medium)
        ) {
            SetupSourcesContent(
                systemFoldersEnabled = true,
                sendIntent = {}
            )
        }
    }
}