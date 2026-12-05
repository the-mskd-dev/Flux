package com.mskd.flux.features.sources.ui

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.features.setup.ui.composables.sourcesAnnotatedString
import com.mskd.flux.features.sources.presentation.SourcesIntent
import com.mskd.flux.system.systemFolderNames
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.UiCommon
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.system_folders
import flux.shared.generated.resources.system_folders_toggle_desc
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SystemSourcesCard(
    systemFoldersEnabled: Boolean,
    sendIntent: (SourcesIntent) -> Unit
) {

    val backgroundColor = MaterialTheme.colorScheme.tertiaryContainer
    val contentColor = MaterialTheme.colorScheme.onTertiaryContainer

    FluxBox(
        modifier = Modifier.padding(horizontal = Design.Space.medium),
        background = backgroundColor
    ) {

        Column(modifier = Modifier.fillMaxWidth()) {

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Design.Space.medium)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text.Content.Title(
                        text = stringResource(Res.string.system_folders),
                        color = contentColor
                    )

                    Switch(
                        checked = systemFoldersEnabled,
                        onCheckedChange = { sendIntent(SourcesIntent.OnSystemFoldersSwitch) },
                    )

                }

                Text.Annotated(
                    text = sourcesAnnotatedString(Res.string.system_folders_toggle_desc),
                    style = Text.Style.contentBody(),
                    color = contentColor
                )

            }

            AnimatedVisibility(
                visible = systemFoldersEnabled,
                enter = Motion.enterTransition(),
                exit = Motion.exitTransition(),
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Design.Space.medium),
                    verticalArrangement = Arrangement.spacedBy(Design.Space.small)
                ) {

                    systemFolderNames.forEach { [name, res] ->
                        SystemSourceItem(
                            painter = painterResource(res),
                            name = name
                        )
                    }

                }

            }

        }

    }

}

@Composable
fun SystemSourceItem(
    painter: Painter,
    name: String
) {

    val backgroundColor = MaterialTheme.colorScheme.secondaryContainer
    val contentColor = MaterialTheme.colorScheme.onSecondaryContainer

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .fillMaxWidth()
            .background(backgroundColor)
            .padding(Design.Space.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)
    ) {

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .size(32.dp)
                .background(MaterialTheme.colorScheme.tertiary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painter,
                tint = MaterialTheme.colorScheme.onTertiary,
                contentDescription = name
            )
        }

        Text.List.Title(
            text = name,
            overflow = TextOverflow.Ellipsis,
            color = contentColor,
            maxLines = 1,
        )

    }

}

@Preview
@Composable
fun SystemSourcesCard_Preview() {
    var enabled by remember { mutableStateOf(true) }
    FluxThemePreview(
        customization = CustomizationDataStore.State(uiTheme = UiCommon.THEME.LIGHT),
    ) {
        Box(modifier = Modifier.padding(Design.Space.medium)) {
            SystemSourcesCard(
                systemFoldersEnabled = enabled,
                sendIntent = {
                    if (it == SourcesIntent.OnSystemFoldersSwitch) {
                        enabled = !enabled
                    }
                }
            )
        }
    }
}