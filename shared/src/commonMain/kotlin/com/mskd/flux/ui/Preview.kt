package com.mskd.flux.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Devices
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
    device = Devices.PIXEL_9,
    showBackground = true
)
@Preview(
    name = "2. Phone Landscape",
    group = "Devices",
    device = "spec:parent=pixel_9,orientation=landscape",
    showBackground = true
)
@Preview(
    name = "3. Foldable Closed",
    group = "Devices",
    heightDp = 841,
    widthDp = 526,
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "4. Foldable 1:1",
    group = "Devices",
    heightDp = 841,
    widthDp = 841,
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "5. Foldable 4:3",
    group = "Devices",
    heightDp = 841,
    widthDp = 1121,
    device = Devices.PIXEL_9_PRO_FOLD,
    showBackground = true
)
@Preview(
    name = "6. Tablet 7\"",
    group = "Devices",
    heightDp = 1121,
    widthDp = 631,
    showBackground = true,
    showSystemUi = true
)
@Preview(
    name = "7. Tablet 10\"",
    group = "Devices",
    heightDp = 1121,
    widthDp = 1993,
    device = Devices.PIXEL_TABLET,
    showBackground = true
)
annotation class FluxPreview


@OptIn(ExperimentalCoilApi::class)
@Composable
fun FluxThemePreview(
    customization: CustomizationDataStore.State = CustomizationDataStore.State(uiTheme = UiCommon.THEME.DARK),
    content: @Composable () -> Unit
) {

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