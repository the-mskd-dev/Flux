package com.mskd.flux.core.network.tmdb.data.dto

import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.core.network.tmdb.data.dto.movie.MovieDto
import com.mskd.flux.core.network.tmdb.data.dto.show.SeasonDto
import com.mskd.flux.core.network.tmdb.data.dto.show.ShowDto
import com.mskd.flux.core.network.tmdb.data.mapper.toDomain
import com.mskd.flux.core.network.tmdb.data.tmdbJson
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class TmdbDtoDecodingTest : FunSpec({

    val json = tmdbJson()

    test("a season decodes when one of its episodes has no air date") {
        // Seen on TMDB (show 306074, season 3): a placeholder "Episode 10" with a null air_date
        val payload = """
            {
              "id": 1, "name": "Season 3", "overview": "", "poster_path": null, "season_number": 3,
              "episodes": [
                {"id": 11, "name": "Lava vs Laser Destruction Test", "overview": "", "runtime": 10,
                 "episode_number": 1, "season_number": 3, "still_path": null, "vote_average": 0.0,
                 "vote_count": 0, "air_date": "2026-03-16", "crew": []},
                {"id": 12, "name": "Episode 10", "overview": "", "runtime": null,
                 "episode_number": 10, "season_number": 3, "still_path": null, "vote_average": 0.0,
                 "vote_count": 0, "air_date": null, "crew": []}
              ]
            }
        """.trimIndent()

        val season = json.decodeFromString<SeasonDto>(payload)

        season.episodes.map { it.releaseDateString } shouldBe listOf("2026-03-16", null)
    }

    test("a season and placeholder episode decode with safe defaults when non-identifier fields are null or omitted") {
        val payload = """
            {
              "id": 2,
              "name": null,
              "overview": null,
              "poster_path": null,
              "season_number": 1,
              "episodes": [
                {
                  "id": 21,
                  "name": null,
                  "overview": null,
                  "runtime": null,
                  "episode_number": 1,
                  "season_number": 1,
                  "still_path": null,
                  "vote_average": null,
                  "vote_count": null,
                  "air_date": null,
                  "crew": []
                }
              ]
            }
        """.trimIndent()

        val season = json.decodeFromString<SeasonDto>(payload)

        season.title shouldBe ""
        season.description shouldBe ""
        season.imagePath shouldBe null
        season.episodes.size shouldBe 1

        val episode = season.episodes.first()
        episode.artworkId shouldBe null
        episode.title shouldBe ""
        episode.description shouldBe ""
        episode.duration shouldBe null
        episode.imagePath shouldBe null
        episode.voteAverage shouldBe 0f
        episode.voteCount shouldBe 0
        episode.releaseDateString shouldBe null
    }

    test("EpisodeDto.toDomain maps null releaseDateString to empty string") {
        val payload = """
            {
              "id": 3,
              "season_number": 1,
              "episodes": [
                {"id": 31, "episode_number": 1, "season_number": 1, "air_date": null, "crew": []}
              ]
            }
        """.trimIndent()

        val episodeDto = json.decodeFromString<SeasonDto>(payload).episodes.first()
        val domainEpisode = episodeDto.toDomain(
            artworkId = 306074L,
            file = UserFile(name = "S01E01.mp4", path = "/shows/S01E01.mp4")
        )

        domainEpisode.releaseDateString shouldBe ""
    }

    test("ShowDto decodes when first_air_date is null or omitted") {
        val nullDatePayload = """
            {
              "id": 100, "name": "Upcoming Show", "overview": "", "poster_path": null,
              "backdrop_path": null, "vote_average": 0.0, "vote_count": 0,
              "first_air_date": null, "genres": []
            }
        """.trimIndent()

        val omittedDatePayload = """
            {
              "id": 101, "name": "Upcoming Show 2", "overview": "", "poster_path": null,
              "backdrop_path": null, "vote_average": 0.0, "vote_count": 0, "genres": []
            }
        """.trimIndent()

        json.decodeFromString<ShowDto>(nullDatePayload).releaseDate shouldBe null
        json.decodeFromString<ShowDto>(omittedDatePayload).releaseDate shouldBe null
    }

    test("MovieDto decodes when release_date is null and toDomain maps it to empty string") {
        val payload = """
            {
              "id": 200, "title": "Upcoming Movie", "overview": "", "runtime": null,
              "poster_path": null, "backdrop_path": null, "vote_average": 0.0,
              "vote_count": 0, "release_date": null, "genres": []
            }
        """.trimIndent()

        val movieDto = json.decodeFromString<MovieDto>(payload)
        movieDto.releaseDate shouldBe null

        val domainMovie = movieDto.toDomain(
            file = UserFile(name = "Upcoming.mp4", path = "/movies/Upcoming.mp4")
        )
        domainMovie.releaseDateString shouldBe ""
    }

})
