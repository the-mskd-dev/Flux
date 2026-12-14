package com.mskd.flux.mockups

import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Genre
import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.core.model.files.FileSource
import com.mskd.flux.core.model.files.UserFile
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.time.Duration.Companion.minutes

object MovieMockups {

    val bigBuckBunnyArtwork = Artwork(
        id = 10378L,
        title = "Big Buck Bunny",
        description = "Follow a day of the life of Big Buck Bunny when he meets three bullying rodents: Frank, Rinky, and Gamera. The rodents amuse themselves by harassing helpless creatures by throwing fruits, nuts and rocks at them. After the deaths of two of Bunny's favorite butterflies, and an offensive attack on Bunny himself, Bunny sets aside his gentle nature and orchestrates a complex plan for revenge.",
        imagePath = "/i9jJzvoXET4D9pOkoEwncSdNNER.jpg",
        bannerPath = "/xtdybjRRZ15mCrPOvEld305myys.jpg",
        type = ContentType.MOVIE,
        genreIds = persistentListOf(16, 35, 10751),
        logoPath = "/fHN6GnpWMjFfRFDahwTtG4XjL20.png",
    )

    val bigBuckBunny = Movie(
        artworkId = 10378L,
        title = "Big Buck Bunny",
        releaseDateString = "2008-04-10",
        description = "Follow a day of the life of Big Buck Bunny when he meets three bullying rodents: Frank, Rinky, and Gamera. The rodents amuse themselves by harassing helpless creatures by throwing fruits, nuts and rocks at them. After the deaths of two of Bunny's favorite butterflies, and an offensive attack on Bunny himself, Bunny sets aside his gentle nature and orchestrates a complex plan for revenge.",
        voteAverage = 6.5f,
        voteCount = 205,
        duration = 8.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "big_buck_bunny.mkv",
            addedDateTime = 0L,
            path = "path/big_buck_bunny.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val fullBigBuckBunny = FullArtwork.FullMovie(
        artwork = bigBuckBunnyArtwork,
        movie = bigBuckBunny,
        genres = persistentListOf(
            Genre(id = 16, name = "Animation"),
            Genre(id = 35, name = "Comedy"),
            Genre(id = 10751, name = "Family"),
        ).toImmutableList(),
    )

    val spiderManBrandNewDayArtwork = Artwork(
        id = 969681L,
        title = "Spider-Man: Brand New Day",
        description = "Fighting crime full-time as Spider-Man in a world that doesn't remember him—and the pressure of seeing his old friends move on without him—sparks a change in Peter Parker he may not have the power to control. But that transformation might also be the only thing that can stop a shocking new threat to the city and those he loves - a powerful villain no one can even see.",
        imagePath = "/bjiS5ipwxb9JFy3XRRN4OAilSeX.jpg",
        bannerPath = "/subj7knTn4DeS6KS7qI66EQKe9i.jpg",
        type = ContentType.MOVIE,
        genreIds = persistentListOf(878, 28, 12),
        logoPath = "/dGMb0iSnNp7UMAHkKX63Kh6AJvy.png",
    )

    val spiderManBrandNewDay = Movie(
        artworkId = 969681L,
        title = "Spider-Man: Brand New Day",
        releaseDateString = "2026-07-29",
        description = "Fighting crime full-time as Spider-Man in a world that doesn't remember him—and the pressure of seeing his old friends move on without him—sparks a change in Peter Parker he may not have the power to control. But that transformation might also be the only thing that can stop a shocking new threat to the city and those he loves - a powerful villain no one can even see.",
        voteAverage = 8.4f,
        voteCount = 7557,
        duration = 145.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "spider_man_brand_new_day.mkv",
            addedDateTime = 0L,
            path = "path/spider_man_brand_new_day.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val fullSpiderManBrandNewDay = FullArtwork.FullMovie(
        artwork = spiderManBrandNewDayArtwork,
        movie = spiderManBrandNewDay,
        genres = persistentListOf(
            Genre(id = 878, name = "Science Fiction"),
            Genre(id = 28, name = "Action"),
            Genre(id = 12, name = "Adventure"),
        ).toImmutableList(),
    )

    val yourNameArtwork = Artwork(
        id = 372058L,
        title = "Your Name.",
        description = "High schoolers Mitsuha and Taki are complete strangers living separate lives. But one night, they suddenly switch places. Mitsuha wakes up in Taki’s body, and he in hers. This bizarre occurrence continues to happen randomly, and the two must adjust their lives around each other.",
        imagePath = "/vfJFJPepRKapMd5G2ro7klIRysq.jpg",
        bannerPath = "/mMtUybQ6hL24FXo0F3Z4j2KG7kZ.jpg",
        type = ContentType.MOVIE,
        genreIds = persistentListOf(16, 10749, 18),
        logoPath = "/zKI7UKmsB5ywy6Rjs3wWvBfhafJ.png",
    )

    val yourName = Movie(
        artworkId = 372058L,
        title = "Your Name.",
        releaseDateString = "2016-07-01",
        description = "High schoolers Mitsuha and Taki are complete strangers living separate lives. But one night, they suddenly switch places. Mitsuha wakes up in Taki’s body, and he in hers. This bizarre occurrence continues to happen randomly, and the two must adjust their lives around each other.",
        voteAverage = 8.5f,
        voteCount = 13297,
        duration = 106.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "your_name.mkv",
            addedDateTime = 0L,
            path = "path/your_name.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val fullYourName = FullArtwork.FullMovie(
        artwork = yourNameArtwork,
        movie = yourName,
        genres = persistentListOf(
            Genre(id = 16, name = "Animation"),
            Genre(id = 10749, name = "Romance"),
            Genre(id = 18, name = "Drama"),
        ).toImmutableList(),
    )

    val avengersInfinityWarArtwork = Artwork(
        id = 299536L,
        title = "Avengers: Infinity War",
        description = "As the Avengers and their allies have continued to protect the world from threats too large for any one hero to handle, a new danger has emerged from the cosmic shadows: Thanos. A despot of intergalactic infamy, his goal is to collect all six Infinity Stones, artifacts of unimaginable power, and use them to inflict his twisted will on all of reality. Everything the Avengers have fought for has led up to this moment - the fate of Earth and existence itself has never been more uncertain.",
        imagePath = "/7WsyChQLEftFiDOVTGkv3hFpyyt.jpg",
        bannerPath = "/mDfJG3LC3Dqb67AZ52x3Z0jU0uB.jpg",
        type = ContentType.MOVIE,
        genreIds = persistentListOf(12, 28, 878),
        logoPath = "/iiFFPJduveJnb6D2TYKL4AFJIFn.png",
    )

    val avengersInfinityWar = Movie(
        artworkId = 299536L,
        title = "Avengers: Infinity War",
        releaseDateString = "2018-04-25",
        description = "As the Avengers and their allies have continued to protect the world from threats too large for any one hero to handle, a new danger has emerged from the cosmic shadows: Thanos. A despot of intergalactic infamy, his goal is to collect all six Infinity Stones, artifacts of unimaginable power, and use them to inflict his twisted will on all of reality. Everything the Avengers have fought for has led up to this moment - the fate of Earth and existence itself has never been more uncertain.",
        voteAverage = 8.2f,
        voteCount = 33633,
        duration = 149.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "avengers_infinity_war.mkv",
            addedDateTime = 0L,
            path = "path/avengers_infinity_war.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val fullAvengersInfinityWar = FullArtwork.FullMovie(
        artwork = avengersInfinityWarArtwork,
        movie = avengersInfinityWar,
        genres = persistentListOf(
            Genre(id = 12, name = "Adventure"),
            Genre(id = 28, name = "Action"),
            Genre(id = 878, name = "Science Fiction"),
        ).toImmutableList(),
    )

    val starWarsRevengeOfTheSithArtwork = Artwork(
        id = 1895L,
        title = "Star Wars: Episode III - Revenge of the Sith",
        description = "When the sinister Sith unveil a thousand-year-old plot to rule the galaxy, the Republic crumbles and from its ashes rises the evil Galactic Empire. Jedi hero Anakin Skywalker must choose a side.",
        imagePath = "/xfSAoBEm9MNBjmlNcDYLvLSMlnq.jpg",
        bannerPath = "/5vDuLrjJXFS9PTF7Q1xzobmYKR9.jpg",
        type = ContentType.MOVIE,
        genreIds = persistentListOf(12, 28, 878),
        logoPath = "/uqVHXsqPzsLyq1M4xfsglaZSN7l.png",
    )

    val starWarsRevengeOfTheSith = Movie(
        artworkId = 1895L,
        title = "Star Wars: Episode III - Revenge of the Sith",
        releaseDateString = "2005-05-17",
        description = "When the sinister Sith unveil a thousand-year-old plot to rule the galaxy, the Republic crumbles and from its ashes rises the evil Galactic Empire. Jedi hero Anakin Skywalker must choose a side.",
        voteAverage = 7.5f,
        voteCount = 15643,
        duration = 140.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "star_wars_revenge_of_the_sith.mkv",
            addedDateTime = 0L,
            path = "path/star_wars_revenge_of_the_sith.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val fullStarWarsRevengeOfTheSith = FullArtwork.FullMovie(
        artwork = starWarsRevengeOfTheSithArtwork,
        movie = starWarsRevengeOfTheSith,
        genres = persistentListOf(
            Genre(id = 12, name = "Adventure"),
            Genre(id = 28, name = "Action"),
            Genre(id = 878, name = "Science Fiction"),
        ).toImmutableList(),
    )

    val artworks = listOf(
        avengersInfinityWarArtwork,
        yourNameArtwork,
        spiderManBrandNewDayArtwork,
        starWarsRevengeOfTheSithArtwork,
        bigBuckBunnyArtwork,
    )

    val movies = listOf(
        avengersInfinityWar,
        yourName,
        spiderManBrandNewDay,
        starWarsRevengeOfTheSith,
        bigBuckBunny,
    )

    val fullMovies = listOf(
        fullAvengersInfinityWar,
        fullYourName,
        fullSpiderManBrandNewDay,
        fullStarWarsRevengeOfTheSith,
        fullBigBuckBunny,
    )

}
