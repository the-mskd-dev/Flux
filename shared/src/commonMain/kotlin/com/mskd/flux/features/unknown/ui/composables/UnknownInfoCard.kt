package com.mskd.flux.features.unknown.ui.composables

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mskd.flux.features.unknown.presentation.UnknownIntent
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.FluxIcon
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.motion.expressivePress
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_help
import org.jetbrains.compose.resources.painterResource

@Composable
fun UnknownInfoCard(
    sendIntent: (UnknownIntent) -> Unit
) {

    FluxBox(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePress()
            .clickable { sendIntent(UnknownIntent.OnInfoTap) }
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)
        ) {

            FluxIcon(
                painter = painterResource(Res.drawable.ic_help),
                contentDescription = "Help icon button"
            )

        }

    }

}

@Composable
fun UnknownInfoCard_Preview() {

    MaterialTheme {
        Box(modifier = Modifier.padding(Design.Space.medium)) {
            UnknownInfoCard(sendIntent = {})
        }
    }

}