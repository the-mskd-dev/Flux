package com.mskd.flux.features.people.ui.components.person

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mskd.flux.features.people.domain.model.PersonDetails
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.LocalUiShapes
import com.mskd.flux.ui.components.InfoChip
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import com.mskd.flux.utils.extensions.formattedText
import com.mskd.flux.utils.extensions.parseTMDBDate
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.age
import flux.shared.generated.resources.born
import flux.shared.generated.resources.died
import flux.shared.generated.resources.known_for_department
import flux.shared.generated.resources.original_name
import flux.shared.generated.resources.place_of_birth
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.datetime.yearsUntil
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@Composable
fun PersonDetails(
    details: PersonDetails
) {

    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val age = details.birthday?.parseTMDBDate()?.let {
        stringResource(Res.string.age, it.yearsUntil(today))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Design.Space.small),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        details.birthday?.parseTMDBDate()?.let { date ->
            val ageText = when {
                details.deathday?.parseTMDBDate() == null && age != null -> " ($age)"
                else -> ""
            }

            date.formattedText?.let {
                InfoChip(text = stringResource(Res.string.born, it) + ageText)
            }
        }

        details.placeOfBirth?.let { placeOfBirth ->
            InfoChip(text = placeOfBirth)
        }

        details.deathday?.parseTMDBDate()?.formattedText?.let { date ->

            val text = when {
                age != null -> "$date ($age)"
                else -> date
            }

            InfoChip(
                text = stringResource(Res.string.died, text),
                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor =  MaterialTheme.colorScheme.onSecondaryContainer
            )

        }

    }

}

@Composable
fun PersonDetailsItem(
    text: String,
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
        verticalAlignment = Alignment.Top
    ) {

        Text.Content.Body(
            text = "•",
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )

        Text.Content.Body(
            modifier = Modifier.weight(1f),
            text = text,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )

    }

}

@Preview
@Composable
fun PersonDetails_Preview() {
    FluxTheme {
        PersonDetails(
            details = PeopleMockup.toPersonDetails()
        )
    }
}