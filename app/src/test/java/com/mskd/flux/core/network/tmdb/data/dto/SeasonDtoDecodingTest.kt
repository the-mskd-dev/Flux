package com.mskd.flux.core.network.tmdb.data.dto

import com.mskd.flux.core.network.tmdb.data.dto.show.SeasonDto
import com.mskd.flux.core.network.tmdb.data.tmdbJson
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SeasonDtoDecodingTest : FunSpec({

    test("a season decodes when one of its episodes has no air date") {

        // Seen on TMDB (show 306074, season 3): a placeholder "Episode 10" with a null air_date
        val json = """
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

        val season = tmdbJson().decodeFromString<SeasonDto>(json)

        season.episodes.map { it.releaseDateString } shouldBe listOf("2026-03-16", "")

    }

})
