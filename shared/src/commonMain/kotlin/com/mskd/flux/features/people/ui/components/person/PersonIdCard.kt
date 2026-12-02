package com.mskd.flux.features.people.ui.components.person

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.people.domain.model.PersonDetails
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.InfoTag
import com.mskd.flux.ui.components.buttons.SmallButton
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.image.FluxImage
import com.mskd.flux.ui.image.rememberIconPlaceholderPainter
import com.mskd.flux.ui.text.Text
import com.mskd.flux.utils.extensions.tmdbImage
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_person

@Composable
fun PersonIdCard(
    details: PersonDetails,
    onBack: () -> Unit
) {

    val placeholder: Painter = rememberIconPlaceholderPainter(icon = Res.drawable.ic_person)

    FluxBox(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Design.Space.large),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                SmallButton(
                    onClick = onBack,
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    contentDescription = "back button"
                )

                details.knownForDepartment?.let {
                    InfoTag(
                        text = it,
                        backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }

            }


            FluxImage(
                modifier = Modifier
                    .clip(CircleShape)
                    .width(200.dp)
                    .aspectRatio(1f),
                path = details.profilePath?.tmdbImage.orEmpty(),
                placeholder = placeholder,
                error = placeholder,
                contentDescription = details.name
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text.MainTitle(
                    text = details.name,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (details.originalName?.equals(details.name) == false) {
                    Text.TopBar.Title(
                        text = details.originalName,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

            }

            PersonDetails(details = details)

        }

    }

}

@Preview
@Composable
fun PersonIdCard_Preview() {
    FluxThemePreview {
        PersonIdCard(
            details = PeopleMockup.toPersonDetails(),
            onBack = {}
        )
    }
}