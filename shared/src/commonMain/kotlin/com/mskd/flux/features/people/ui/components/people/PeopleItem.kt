package com.mskd.flux.features.people.ui.components.people

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.image.FluxImage
import com.mskd.flux.ui.image.rememberIconPlaceholderPainter
import com.mskd.flux.ui.motion.expressivePress
import com.mskd.flux.ui.text.Text
import com.mskd.flux.utils.extensions.tmdbImage
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_person

@Composable
fun PeopleItem(
    person: Person,
    placeholder: Painter = rememberIconPlaceholderPainter(icon = Res.drawable.ic_person),
    onClick: () -> Unit = {}
) {

    Column(
        modifier = Modifier.width(130.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Surface(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxWidth()
                .expressivePress(),
            shape = CircleShape,
            shadowElevation = Design.Elevation.itemShadow,
            onClick = onClick
        ) {

            FluxImage(
                modifier = Modifier.fillMaxSize(),
                path = person.profilePath?.tmdbImage.orEmpty(),
                placeholder = placeholder,
                error = placeholder,
                contentDescription = person.name
            )

        }

        Column(
            modifier = Modifier.padding(all = Design.Space.small),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text.Adaptive(
                modifier = Modifier.fillMaxWidth(),
                text = person.role,
                color = MaterialTheme.colorScheme.onBackground,
                minLines = 2,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    maxFontSize = MaterialTheme.typography.titleSmall.fontSize,
                    minFontSize = MaterialTheme.typography.labelSmall.fontSize
                ),
            )

            Text.Adaptive(
                modifier = Modifier.fillMaxWidth(),
                text = person.name,
                color = MaterialTheme.colorScheme.secondary,
                minLines = 2,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    maxFontSize = MaterialTheme.typography.titleSmall.fontSize,
                    minFontSize = MaterialTheme.typography.labelSmall.fontSize
                ),
            )

        }

    }

}

@Preview
@Composable
fun PeopleItem_Preview() {
    FluxThemePreview {
        Box() {
            PeopleItem(
                person = PeopleMockup.all.random(),
                onClick = {}
            )
        }
    }
}