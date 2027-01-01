package com.mskd.flux.features.show.ui.composables

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.mskd.flux.features.identification.presentation.IdentificationAvailability
import com.mskd.flux.features.show.presentation.ShowIntent
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.items.CheckCase
import com.mskd.flux.ui.modal.menu.FluxPopUpMenu
import com.mskd.flux.ui.modal.menu.FluxPopUpMenuItem
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_eraser
import flux.shared.generated.resources.ic_search
import flux.shared.generated.resources.identification_select_data
import flux.shared.generated.resources.more_info
import flux.shared.generated.resources.reset_progress
import flux.shared.generated.resources.show_logo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShowDropDownMenu(
    isVisible: Boolean,
    showLogo: Boolean,
    identification: IdentificationAvailability,
    onDismissRequest: () -> Unit,
    sendIntent: (ShowIntent) -> Unit
) {

    FluxPopUpMenu(
        isVisible = isVisible,
        onDismissRequest = onDismissRequest,
        items = listOfNotNull(
            FluxPopUpMenuItem(
                text = stringResource(Res.string.more_info),
                onClick = {
                    sendIntent(ShowIntent.OpenShowInfo)
                    onDismissRequest()
                },
                leadingIcon = { Icon(imageVector = Icons.Outlined.Info, contentDescription = stringResource(Res.string.more_info)) },
            ),
            FluxPopUpMenuItem(
                text = stringResource(Res.string.reset_progress),
                onClick = {
                    sendIntent(ShowIntent.ShowResetProgressDialog)
                    onDismissRequest()
                },
                leadingIcon = { Icon(painter = painterResource(Res.drawable.ic_eraser), contentDescription = stringResource(Res.string.reset_progress)) },
            ),
            // Manual identification
            FluxPopUpMenuItem(
                text = stringResource(Res.string.identification_select_data),
                onClick = {
                    sendIntent(ShowIntent.ShowIdentificationDialog)
                    onDismissRequest()
                },
                leadingIcon = { Icon(painter = painterResource(Res.drawable.ic_search), contentDescription = stringResource(Res.string.identification_select_data)) },
                enabled = identification == IdentificationAvailability.ENABLED,
            ).takeIf { identification != IdentificationAvailability.HIDDEN },
            // Show logo
            FluxPopUpMenuItem(
                text = stringResource(Res.string.show_logo),
                onClick = {
                    sendIntent(ShowIntent.ToggleShowLogo)
                    onDismissRequest()
                },
                leadingIcon = {
                    CheckCase(
                        selected = showLogo,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                },
            ).takeIf { !Design.global.oldBlurredHeader },
        )
    )

}