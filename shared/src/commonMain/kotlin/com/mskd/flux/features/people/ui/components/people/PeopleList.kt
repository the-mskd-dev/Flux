package com.mskd.flux.features.people.ui.components.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.dimensions.itemWidthFor
import com.mskd.flux.ui.image.rememberIconPlaceholderPainter
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.cast
import flux.shared.generated.resources.ic_person
import org.jetbrains.compose.resources.stringResource

@Composable
fun PeopleList(
    people: List<Person>,
    startPadding: Dp = 0.dp,
    endPadding: Dp = 0.dp,
    onClick: (Person) -> Unit = {}
) {

    if (people.isEmpty())
        return

    val placeholder = rememberIconPlaceholderPainter(icon = Res.drawable.ic_person)
    val start = startPadding + Design.Space.medium
    val end = endPadding + Design.Space.medium

    Column(
        modifier = Modifier,
        verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text.Content.Title(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.cast),
            color = MaterialTheme.colorScheme.onBackground
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .bleedHorizontal(start = start, end = end),
            horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
            verticalAlignment = Alignment.Top,
            contentPadding = PaddingValues(start = start, end = end)
        ) {

            items(items = people, key = { it.creditId }) { person ->

                PeopleItem(
                    person = person,
                    placeholder = placeholder,
                    onClick = { onClick(person) }
                )

            }

        }

    }

}

@Preview
@Composable
fun PeopleList_Preview() {
    FluxThemePreview {
        Box(modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Design.Space.medium)
        ) {
            PeopleList(
                people = PeopleMockup.all,
                onClick = {}
            )
        }
    }
}