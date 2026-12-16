package com.mskd.flux.mockups

import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.core.model.files.FileSource
import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.features.history.domain.model.HistoryEntry
import kotlin.time.Duration.Companion.minutes

object MediaMockups {

    val movieArtwork = MovieMockups.yourNameArtwork
    val movieArtwork2 = MovieMockups.spiderManBrandNewDayArtwork

    val movie = MovieMockups.yourName
    val movie2 = MovieMockups.spiderManBrandNewDay

    val showArtwork = ShowMockups.narutoShippudenArtwork

    val season1 = ShowMockups.narutoShippudenSeason1
    val season2 = ShowMockups.narutoShippudenSeason2
    val season3 = ShowMockups.narutoShippudenSeason3

    val narutoSeasons = ShowMockups.narutoSeasons
    val seasons = narutoSeasons

    val episode1 = ShowMockups.narutoShippudenS1E1
    val episode2 = ShowMockups.narutoShippudenS1E2
    val episode3 = ShowMockups.narutoShippudenS2E33

    val narutoEpisodes = ShowMockups.narutoEpisodes
    val episodes = listOf(episode1, episode2, episode3)

    val episodesWithStatus = ShowMockups.narutoEpisodesWithStatus

    val unknownArtwork = Artwork.UNKNOWN

    val unknownEpisode = Episode(
        file = UserFile(
            name = "unknown episode S02E03.mkv",
            addedDateTime = 0L,
            path = "path/unknown_episode_S02E03.mkv",
            source = FileSource.LOCAL,
        ),
        duration = 23.minutes.inWholeMilliseconds,
    )

    val unknownMovie = Episode(
        file = UserFile(
            name = "unknown movie.mkv",
            addedDateTime = 0L,
            path = "path/unknown_movie.mkv",
            source = FileSource.LOCAL,
        ),
        duration = 95.minutes.inWholeMilliseconds,
    )

    val identifiedArtworks = listOf(
        MovieMockups.avengersInfinityWarArtwork,
        MovieMockups.yourNameArtwork,
        ShowMockups.narutoShippudenArtwork,
        ShowMockups.frierenArtwork,
        MovieMockups.spiderManBrandNewDayArtwork,
        ShowMockups.haikyuArtwork,
        MovieMockups.starWarsRevengeOfTheSithArtwork,
        ShowMockups.dexterArtwork,
        MovieMockups.bigBuckBunnyArtwork,
        ShowMockups.gossipGirlArtwork,
    )

    val artworks = identifiedArtworks + unknownArtwork

    val movies = MovieMockups.movies
    val unknowns = listOf(unknownEpisode, unknownMovie)
    val allMedias = movies + episodes + unknowns

    val fullMovie = MovieMockups.fullYourName
    val featuredFullMovie = MovieMockups.fullAvengersInfinityWar
    val fullShow = ShowMockups.fullNarutoShippuden

    val historyEntries = listOf(
        HistoryEntry(
            media = MovieMockups.avengersInfinityWar.copy(
                status = Status.IS_WATCHING,
                currentTime = 92.minutes.inWholeMilliseconds,
            ),
            timestamp = 1_700_000_300_000L,
            title = MovieMockups.avengersInfinityWarArtwork.title,
        ),
        HistoryEntry(
            media = ShowMockups.narutoShippudenS1E3.copy(
                status = Status.IS_WATCHING,
                currentTime = 13.minutes.inWholeMilliseconds,
            ),
            timestamp = 1_700_000_200_000L,
            title = ShowMockups.narutoShippudenArtwork.title,
        ),
        HistoryEntry(
            media = ShowMockups.dexterS1E1.copy(
                status = Status.IS_WATCHING,
                currentTime = 19.minutes.inWholeMilliseconds,
            ),
            timestamp = 1_700_000_100_000L,
            title = ShowMockups.dexterArtwork.title,
        ),
    )

}
