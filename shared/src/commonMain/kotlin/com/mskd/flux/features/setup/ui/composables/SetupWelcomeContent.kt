package com.mskd.flux.features.setup.ui.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.LocalUiShapes
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_play
import flux.shared.generated.resources.welcome
import flux.shared.generated.resources.welcome_description
import flux.shared.generated.resources.welcome_features
import flux.shared.generated.resources.welcome_features_titles
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SetupWelcomeContent() {

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Design.Space.medium),

    ) {

        Text.MainTitle(
            text = stringResource(Res.string.welcome),
            color = MaterialTheme.colorScheme.onSurface
        )

        Text.Content.Body(
            text = stringResource(Res.string.welcome_description),
            color = MaterialTheme.colorScheme.onSurface
        )

        val titles = stringArrayResource(Res.array.welcome_features_titles)
        val features = stringArrayResource(Res.array.welcome_features)
        val icons = listOf(
            "\uD83C\uDF7F",
            "\uD83D\uDCFA",
            "\uD83C\uDFA8",
        )

        titles.forEachIndexed { index, title ->

            SetupItem(
                title = title,
                content = features.getOrNull(index).orEmpty(),
                icon = {
                    Text.Content.Body(
                        text = icons.getOrNull(index) ?: "✨",
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            )

        }

    }

}

@Composable
@FluxPreview
fun SetupWelcomeContent_Preview() {
    FluxThemePreview {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            SetupWelcomeContent()
        }
    }
}