package com.mskd.flux.features.customization.ui.composables

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.components.containers.ExpressiveRow
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.corners
import flux.shared.generated.resources.large
import flux.shared.generated.resources.medium
import flux.shared.generated.resources.small
import flux.shared.generated.resources.validate
import org.jetbrains.compose.resources.stringResource

@Composable
fun CornersDialog(
    value: Int,
    onValidate: (Int) -> Unit,
    onDismiss: () -> Unit,
) {

    var currentValue by remember { mutableIntStateOf(value) }
    val animatedValue by animateIntAsState(currentValue)

    FluxDialog(
        onDismiss = onDismiss,
        validate = ButtonEntry(
            text = stringResource(Res.string.validate),
            action = { onValidate(currentValue) }
        ),
        title = stringResource(Res.string.corners),
        content = {

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Design.Space.large)
            ) {

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth(.5f)
                        .aspectRatio(4f/3f)
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(animatedValue.dp)
                        ),
                )

                ExpressiveRow(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(
                        ButtonGroupDefaults.ConnectedSpaceBetween
                    )
                ) {

                    val [small, medium, large] = createRefs()

                    CornerOption(
                        modifier = Modifier.expressiveSideBounce(
                            ref = small,
                            right = medium
                        ),
                        value = 8,
                        currentValue = currentValue,
                        onClick = { currentValue = it },
                        text = stringResource(Res.string.small)
                    )

                    CornerOption(
                        modifier = Modifier.expressiveSideBounce(
                            ref = medium,
                            left = small,
                            right = large
                        ),
                        value = 16,
                        currentValue = currentValue,
                        onClick = { currentValue = it },
                        text = stringResource(Res.string.medium)
                    )

                    CornerOption(
                        modifier = Modifier.expressiveSideBounce(
                            ref = large,
                            left = medium,
                        ),
                        value = 24,
                        currentValue = currentValue,
                        onClick = { currentValue = it },
                        text = stringResource(Res.string.large)
                    )

                }

            }

        }
    )

}

@Composable
fun CornerOption(
    modifier: Modifier = Modifier,
    value: Int,
    currentValue: Int,
    text: String,
    onClick: (Int) -> Unit,
) {

    ToggleButton(
        modifier = modifier ,
        checked = currentValue == value,
        onCheckedChange = { onClick(value) },
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
    ) {
        Text.Card.Body(text = text)
    }

}

@Preview
@Composable
fun CornersDialog_Preview() {
    FluxTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {

            CornersDialog(
                value = 12,
                onValidate = {},
                onDismiss = {}
            )

        }
    }
}