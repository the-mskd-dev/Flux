package com.mskd.flux.features.setup.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.setup.ui.composables.SetupWelcomeContent
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.fillMaxWidthWithLimit
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_flux
import flux.shared.generated.resources.next
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SetupScreen(
    onNext: () -> Unit,
) {

    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidthWithLimit()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .padding(
                    top = Design.Space.medium,
                    bottom = 88.dp
                ),
            verticalArrangement = Arrangement.spacedBy(Design.Space.large)
        ) {

            Image(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = Design.Space.medium),
                painter = painterResource(Res.drawable.ic_flux),
                contentDescription = "logo",
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary),
            )

            Box(
                modifier = Modifier.padding(horizontal = Design.Space.medium)
            ) {
                SetupWelcomeContent()
            }

        }

        ExtendedFloatingActionButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom + WindowInsetsSides.End))
                .padding(all = Design.Space.medium),
            onClick = onNext
        ) {
            Text.Button.Default(stringResource(Res.string.next))
        }

    }

}

@FluxPreview
@Composable
fun SetupScreen_Preview() {
    FluxThemePreview {
        SetupScreen(
            onNext = {}
        )
    }
}
