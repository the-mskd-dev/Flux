package com.mskd.flux.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.ComposeUiFlags
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.LocalAsyncImagePreviewHandler
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_help
import org.jetbrains.compose.resources.painterResource

@Target(AnnotationTarget.ANNOTATION_CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@Preview(
    name = "1. Phone",
    group = "Devices",
    device = "spec:width=411dp,height=923dp,dpi=420",
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "2. Phone Landscape",
    group = "Devices",
    device = "spec:width=411dp,height=923dp,dpi=420,orientation=landscape",
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "3. Foldable Closed",
    group = "Devices",
    device = "spec:width=525dp,height=840dp,dpi=420",
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "4. Foldable 4:3",
    group = "Devices",
    device = "spec:width=1120dp,height=840dp,dpi=420",
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "5. Foldable 1:1",
    group = "Devices",
    device = "spec:width=840dp,height=840dp,dpi=420",
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "6. Tablet 7\"",
    group = "Devices",
    device = "spec:width=600dp,height=1067dp,dpi=240",
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "7. Tablet 10\"",
    group = "Devices",
    device = "spec:width=1280dp,height=720dp,dpi=320",
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "8. Tablet 10\" portrait",
    group = "Devices",
    device = "spec:height=1280dp,width=720dp,dpi=320",
    showBackground = true,
    showSystemUi = true
)
annotation class FluxPreview


@OptIn(ExperimentalCoilApi::class, ExperimentalComposeUiApi::class)
@Composable
fun FluxThemePreview(
    customization: CustomizationDataStore.State = CustomizationDataStore.State(uiTheme = UiCommon.THEME.DARK),
    content: @Composable () -> Unit
) {

    ComposeUiFlags.isMediaQueryIntegrationEnabled = true

    val previewHandler = rememberPreviewImageHandler()

    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
        FluxTheme(customization = customization) {
            content()
        }
    }

}

@Preview
@Composable
fun Drawable_Preview() {
    FluxTheme {
        Box(
            modifier = Modifier.padding(100.dp),
            contentAlignment = Alignment.Center
        ) {

            Image(
                painter = painterResource(Res.drawable.ic_help),
                contentDescription = "preview"
            )

        }
    }
}