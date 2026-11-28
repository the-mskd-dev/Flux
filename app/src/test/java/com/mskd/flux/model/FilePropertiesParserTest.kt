package com.mskd.flux.model

import com.mskd.flux.core.model.files.FilePropertiesParser
import com.mskd.flux.core.model.files.UserFile
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class FilePropertiesParserTest : FunSpec({

    test("quick test") {

        val filename = "Spider.man.brand.new.day.mp4"

        val userFile = UserFile(
            name = filename,
            path = "",
            realPath = "La légende de Korra/Season 1/$filename"
        )

        val properties = userFile.nameProperties

        println(
            """
            === NameProperties Inspection ===
            Title   : ${properties.title}
            Year    : ${properties.year}
            Season  : ${properties.season}
            Episode : ${properties.episode}
            =================================
            """.trimIndent()
        )


    }

    context("movies - name properties from name") {
        withData(
            nameFn = { it.file.name },
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Inception.mp4",
                    path = "",
                ),
                expectedTitle = "inception",
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Spider-man(2002).mp4",
                    path = "",
                ),
                expectedTitle = "spider man",
                expectedYear = 2002
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Captain-America-The-Winter-Soldier-(2014).mp4",
                    path = "",
                ),
                expectedTitle = "captain america the winter soldier",
                expectedYear = 2014
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "the dark[480p][faselhd] knight rises [blu ray].mp4",
                    path = "",
                ),
                expectedTitle = "the dark knight rises",
            )
        ) { testCase ->

            val nameProperties = testCase.file.nameProperties
            nameProperties.title.shouldBe(testCase.expectedTitle, "Title mismatch")
            nameProperties.year.shouldBe(testCase.expectedYear, "Year mismatch")
            nameProperties.season.shouldBe(testCase.expectedSeason, "Season mismatch")
            nameProperties.episode.shouldBe(testCase.expectedEpisode, "Episode mismatch")
            nameProperties.tmdbId.shouldBe(testCase.expectedTmdbId, "TMDB ID mismatch")

        }
    }

    context("movies - name properties from path") {
        withData(
            nameFn = { it.file.name },
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "INCEPTION.MULTI.VF2.1080P.WEB.X264-FW.MKV",
                    path = "",
                    realPath = "Flux/Inception/INCEPTION.MULTI.VF2.1080P.WEB.X264-FW.MKV"
                ),
                expectedTitle = "inception",
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "SPIDER-MAN.2002.MULTI.VF2.1080P.WEB.X264-FW.MKV",
                    path = "",
                    realPath = "Flux/Spider-man (2002)/SPIDER-MAN.2002.MULTI.VF2.1080P.WEB.X264-FW.MKV"
                ),
                expectedTitle = "spider man",
                expectedYear = 2002
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Captain.America.The.Winter.Soldier.2014.MULTI.VF2.1080P.WEB.X264-FW.MKV",
                    path = "",
                    realPath = "Flux/Captain America The Winter Soldier (2014)/Captain.America.The.Winter.Soldier.2014.MULTI.VF2.1080P.WEB.X264-FW.MKV"
                ),
                expectedTitle = "captain america the winter soldier",
                expectedYear = 2014
            ),
        ) { testCase ->

            val nameProperties = testCase.file.nameProperties
            nameProperties.title.shouldBe(testCase.expectedTitle, "Title mismatch")
            nameProperties.year.shouldBe(testCase.expectedYear, "Year mismatch")
            nameProperties.season.shouldBe(testCase.expectedSeason, "Season mismatch")
            nameProperties.episode.shouldBe(testCase.expectedEpisode, "Episode mismatch")
            nameProperties.tmdbId.shouldBe(testCase.expectedTmdbId, "TMDB ID mismatch")

        }
    }

    context("shows - name properties from name") {
        withData(
            nameFn = { it.file.name },
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Naruto S01E01.mp4",
                    path = "",
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 1
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Naruto S01E133.mp4",
                    path = "",
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 133
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Naruto S01E1033.mp4",
                    path = "",
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 1033
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Naruto_s02e09.mp4",
                    path = "",
                ),
                expectedTitle = "naruto",
                expectedSeason = 2,
                expectedEpisode = 9
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective Conan_s01.e02.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective Conan_s1e2.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective-Conan_s1e2.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective Conan_s01e02.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective-Conan_s01e02.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective Conan_1x02.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective-Conan_1x02.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective Conan_se1.ep2.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective-Conan_se1.ep2.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective Conan-season1.episode2.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Detective-Conan-season1.episode2.mkv",
                    path = "",
                ),
                expectedTitle = "detective conan",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Hunter-X-Hunter (2011) season1.episode2.mkv",
                    path = "",
                ),
                expectedTitle = "hunter x hunter",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedYear = 2011
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "Hunter-X-Hunter (1999)_s01e02.mkv",
                    path = "",
                ),
                expectedTitle = "hunter x hunter",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedYear = 1999
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "NARUTO.S04E1045.MULTi.1080p.BluRay.x265-FERVEX.mkv",
                    path = "",
                ),
                expectedTitle = "naruto",
                expectedSeason = 4,
                expectedEpisode = 1045
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "black clover s2[animeify] e06[fhd].mkv",
                    path = "",
                ),
                expectedTitle = "black clover",
                expectedSeason = 2,
                expectedEpisode = 6
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "dexter[1080p][faselhd] resurrection (season 2 - episode 1).mkv",
                    path = "",
                ),
                expectedTitle = "dexter resurrection",
                expectedSeason = 2,
                expectedEpisode = 1
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "silo[1080p][faselhd] (season 3 - episode 7).mkv",
                    path = "",
                ),
                expectedTitle = "silo",
                expectedSeason = 3,
                expectedEpisode = 7
            ),
        ) { testCase ->

            val nameProperties = testCase.file.nameProperties
            nameProperties.title.shouldBe(testCase.expectedTitle, "Title mismatch")
            nameProperties.year.shouldBe(testCase.expectedYear, "Year mismatch")
            nameProperties.season.shouldBe(testCase.expectedSeason, "Season mismatch")
            nameProperties.episode.shouldBe(testCase.expectedEpisode, "Episode mismatch")
            nameProperties.tmdbId.shouldBe(testCase.expectedTmdbId, "TMDB ID mismatch")

        }
    }

    context("shows - name properties from path") {
        withData(
            nameFn = { it.file.realPath },
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "01.mp4",
                    path = "",
                    realPath = "Flux/Naruto/1/01.mp4"
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 1
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "S01E02.mp4",
                    path = "",
                    realPath = "Flux/Naruto/S01E02.mp4"
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 2
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "1.mp4",
                    path = "",
                    realPath = "Flux/Naruto/2/1.mp4"
                ),
                expectedTitle = "naruto",
                expectedSeason = 2,
                expectedEpisode = 1
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "1.mp4",
                    path = "",
                    realPath = "Flux/Naruto/season 1/3.mp4"
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 3
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "1.mp4",
                    path = "",
                    realPath = "Flux/Naruto/Season3/1.mp4"
                ),
                expectedTitle = "naruto",
                expectedSeason = 3,
                expectedEpisode = 1
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "04.mp4",
                    path = "",
                    realPath = "Flux/Naruto/Season 01/04.mp4"
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 4
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "s05.e01.mp4",
                    path = "",
                    realPath = "Flux/Naruto/s05.e01.mp4"
                ),
                expectedTitle = "naruto",
                expectedSeason = 5,
                expectedEpisode = 1
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "10.mkv",
                    path = "",
                    realPath = "Naruto/S5/10.mkv"
                ),
                expectedTitle = "naruto",
                expectedSeason = 5,
                expectedEpisode = 10
            ),
        ) { testCase ->

            val nameProperties = testCase.file.nameProperties
            nameProperties.title.shouldBe(testCase.expectedTitle, "Title mismatch")
            nameProperties.year.shouldBe(testCase.expectedYear, "Year mismatch")
            nameProperties.season.shouldBe(testCase.expectedSeason, "Season mismatch")
            nameProperties.episode.shouldBe(testCase.expectedEpisode, "Episode mismatch")
            nameProperties.tmdbId.shouldBe(testCase.expectedTmdbId, "TMDB ID mismatch")

        }
    }

    context("TMDB ID - name properties from name") {
        withData(
            nameFn = { it.file.name },
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Dune {tmdb-438631} (2021).mkv", path = ""),
                expectedTitle = "dune",
                expectedYear = 2021,
                expectedTmdbId = 438631
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "{tmdb-438631} Dune.mkv", path = ""),
                expectedTitle = "dune",
                expectedTmdbId = 438631
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Dune (2021) {tmdb-438631}.mkv", path = ""),
                expectedTitle = "dune",
                expectedYear = 2021,
                expectedTmdbId = 438631
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Game of Thrones {tmdb-1399} S01E02.mkv", path = ""),
                expectedTitle = "game of thrones",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedTmdbId = 1399
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Dune {TMDB-438631}.mkv", path = ""),
                expectedTitle = "dune",
                expectedTmdbId = 438631
            ),
            // No title next to the ID: the season and the episode still make it an episode
            UserFileTestCases.FileProperties(
                file = UserFile(name = "{tmdb-1399} S01E02.mkv", path = ""),
                expectedTitle = "",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedTmdbId = 1399
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "S01E02 {tmdb-1399}.mkv", path = ""),
                expectedTitle = "",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedTmdbId = 1399
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "{tmdb-1399} - 1x02.mkv", path = ""),
                expectedTitle = "",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedTmdbId = 1399
            ),
        ) { testCase ->

            val nameProperties = testCase.file.nameProperties
            nameProperties.title.shouldBe(testCase.expectedTitle, "Title mismatch")
            nameProperties.year.shouldBe(testCase.expectedYear, "Year mismatch")
            nameProperties.season.shouldBe(testCase.expectedSeason, "Season mismatch")
            nameProperties.episode.shouldBe(testCase.expectedEpisode, "Episode mismatch")
            nameProperties.tmdbId.shouldBe(testCase.expectedTmdbId, "TMDB ID mismatch")

        }
    }

    context("TMDB ID - name properties from path") {
        withData(
            nameFn = { it.file.realPath },
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Dune.mkv", path = "", realPath = "movies/Dune {tmdb-438631}/Dune.mkv"),
                expectedTitle = "dune",
                expectedTmdbId = 438631
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Dune.mkv", path = "", realPath = "movies/{tmdb-438631}/Dune.mkv"),
                expectedTitle = "dune",
                expectedTmdbId = 438631
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "02.mkv", path = "", realPath = "shows/Game of Thrones {tmdb-1399}/1/02.mkv"),
                expectedTitle = "game of thrones",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedTmdbId = 1399
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "S01E02.mkv", path = "", realPath = "shows/Game of Thrones {tmdb-1399}/S01E02.mkv"),
                expectedTitle = "game of thrones",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedTmdbId = 1399
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "02.mkv", path = "", realPath = "shows/show name/1/02.mkv"),
                expectedTitle = "show name",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedTmdbId = null
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "{tmdb-1399} S01E02.mkv", path = "", realPath = "Flux/{tmdb-1399} S01E02.mkv"),
                expectedTitle = "",
                expectedSeason = 1,
                expectedEpisode = 2,
                expectedTmdbId = 1399
            ),
        ) { testCase ->

            val nameProperties = testCase.file.nameProperties
            nameProperties.title.shouldBe(testCase.expectedTitle, "Title mismatch")
            nameProperties.year.shouldBe(testCase.expectedYear, "Year mismatch")
            nameProperties.season.shouldBe(testCase.expectedSeason, "Season mismatch")
            nameProperties.episode.shouldBe(testCase.expectedEpisode, "Episode mismatch")
            nameProperties.tmdbId.shouldBe(testCase.expectedTmdbId, "TMDB ID mismatch")

        }
    }

    context("movies - square brackets in name") {
        withData(
            nameFn = { "${it.file.realPath.ifEmpty { "-" }} | ${it.file.name}" },
            UserFileTestCases.FileProperties(
                file = UserFile(name = "[Group] Inception (2010) [1080p].mkv", path = ""),
                expectedTitle = "inception",
                expectedYear = 2010,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "My[tag]Movie.mkv", path = ""),
                expectedTitle = "my movie",
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Spider-Man [2002].mkv", path = ""),
                expectedTitle = "spider man",
                expectedYear = 2002,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Spider-Man[2002].mkv", path = ""),
                expectedTitle = "spider man",
                expectedYear = 2002,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "[2021] Dune.mkv", path = ""),
                expectedTitle = "dune",
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "[REC].mkv", path = ""),
                expectedTitle = "rec",
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "[REC] (2007).mkv", path = ""),
                expectedTitle = "rec",
                expectedYear = 2007,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "[REC].mkv", path = "", realPath = "Movies/[REC].mkv"),
                expectedTitle = "rec",
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "[1080p].mkv", path = "", realPath = "Movies/Inception/[1080p].mkv"),
                expectedTitle = "inception",
            ),
        ) { testCase ->
            val properties = testCase.file.nameProperties
            properties.title shouldBe testCase.expectedTitle
            properties.year shouldBe testCase.expectedYear
            properties.season shouldBe testCase.expectedSeason
            properties.episode shouldBe testCase.expectedEpisode
            properties.tmdbId shouldBe testCase.expectedTmdbId
        }
    }

    context("shows - square brackets in name") {
        withData(
            nameFn = { it.file.name },
            UserFileTestCases.FileProperties(
                file = UserFile(name = "[SubsPlease] Naruto - S01E01 [1080p].mkv", path = ""),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 1,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Naruto[FR]S01E01.mkv", path = ""),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 1,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "Hunter-X-Hunter [2011] S01E02.mkv", path = ""),
                expectedTitle = "hunter x hunter",
                expectedYear = 2011,
                expectedSeason = 1,
                expectedEpisode = 2,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(name = "[SubsPlease] S01E01 [1080p].mkv", path = ""),
                expectedTitle = "",
                expectedSeason = 1,
                expectedEpisode = 1,
            ),
        ) { testCase ->
            val properties = testCase.file.nameProperties
            properties.title shouldBe testCase.expectedTitle
            properties.year shouldBe testCase.expectedYear
            properties.season shouldBe testCase.expectedSeason
            properties.episode shouldBe testCase.expectedEpisode
            properties.tmdbId shouldBe testCase.expectedTmdbId
        }
    }

    context("shows - square brackets in path") {
        withData(
            nameFn = { it.file.realPath },
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "[SubsPlease] 01 [1080p].mkv",
                    path = "",
                    realPath = "Naruto/Season 1/[SubsPlease] 01 [1080p].mkv",
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 1,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "01.mkv",
                    path = "",
                    realPath = "[SubsPlease] Naruto/Season 1/01.mkv",
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 1,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "[SubsPlease] S01E02 [1080p].mkv",
                    path = "",
                    realPath = "Flux/Naruto/[SubsPlease] S01E02 [1080p].mkv",
                ),
                expectedTitle = "naruto",
                expectedSeason = 1,
                expectedEpisode = 2,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "02.mkv",
                    path = "",
                    realPath = "shows/Hunter X Hunter [2011]/Season 1/02.mkv",
                ),
                expectedTitle = "hunter x hunter",
                expectedYear = 2011,
                expectedSeason = 1,
                expectedEpisode = 2,
            ),
        ) { testCase ->
            val properties = testCase.file.nameProperties
            properties.title shouldBe testCase.expectedTitle
            properties.year shouldBe testCase.expectedYear
            properties.season shouldBe testCase.expectedSeason
            properties.episode shouldBe testCase.expectedEpisode
            properties.tmdbId shouldBe testCase.expectedTmdbId
        }
    }

    context("TMDB ID combined with square brackets") {
        withData(
            nameFn = { "${it.file.realPath.ifEmpty { "-" }} | ${it.file.name}" },
            UserFileTestCases.FileProperties(
                file = UserFile(name = "[Group] Dune {tmdb-438631} [1080p].mkv", path = ""),
                expectedTitle = "dune",
                expectedTmdbId = 438631,
            ),
            UserFileTestCases.FileProperties(
                file = UserFile(
                    name = "01.mkv",
                    path = "",
                    realPath = "[Group] Game of Thrones {tmdb-1399}/Season 1/01.mkv",
                ),
                expectedTitle = "game of thrones",
                expectedSeason = 1,
                expectedEpisode = 1,
                expectedTmdbId = 1399,
            ),
        ) { testCase ->
            val properties = testCase.file.nameProperties
            properties.title shouldBe testCase.expectedTitle
            properties.year shouldBe testCase.expectedYear
            properties.season shouldBe testCase.expectedSeason
            properties.episode shouldBe testCase.expectedEpisode
            properties.tmdbId shouldBe testCase.expectedTmdbId
        }
    }

    context("TMDB ID - only the {tmdb-ID} notation is an ID") {
        withData(
            nameFn = { "${it.file.realPath.ifEmpty { "-" }} | ${it.file.name}" },
            // Other notations in the file name
            UserFileTestCases.TmdbId(
                file = UserFile(
                    name = "Movie 438631.mkv",
                    path = ""
                ),
                expectedTmdbId = null
            ),
            UserFileTestCases.TmdbId(
                file = UserFile(
                    name = "Movie <438631>.mkv",
                    path = ""
                ),
                expectedTmdbId = null
            ),
            UserFileTestCases.TmdbId(
                file = UserFile(
                    name = "Movie {438631}.mkv",
                    path = ""
                ),
                expectedTmdbId = null
            ),
            UserFileTestCases.TmdbId(
                file = UserFile(
                    name = "Movie {tmdb-}.mkv",
                    path = ""
                ),
                expectedTmdbId = null
            ),
            // Season guard: a season number in a folder name is never a TMDB ID
            UserFileTestCases.TmdbId(
                file = UserFile(
                    name = "02.mkv",
                    path = "",
                    realPath = "shows/show name/1/02.mkv"),
                expectedTmdbId = null
            ),
            UserFileTestCases.TmdbId(
                file = UserFile(
                    name = "S02E05.mkv",
                    path = "",
                    realPath = "shows/show name/2/S02E05.mkv"),
                expectedTmdbId = null
            ),
            // Bare numeric folders
            UserFileTestCases.TmdbId(
                file = UserFile(
                    name = "Film.mkv",
                    path = "",
                    realPath = "movies/2001/Film.mkv"),
                expectedTmdbId = null
            ),
            UserFileTestCases.TmdbId(
                file = UserFile(
                    name = "02.mkv",
                    path = "",
                    realPath = "shows/1399/1/02.mkv"),
                expectedTmdbId = null
            ),
            // Priority: ID in the file name before ID in the folder name
            UserFileTestCases.TmdbId(
                file = UserFile(
                    name = "Other {tmdb-42} S01E01.mkv",
                    path = "",
                    realPath = "shows/Show {tmdb-1399}/Other {tmdb-42} S01E01.mkv"
                ),
                expectedTmdbId = 42
            ),
        ) { testCase ->

            testCase.file.nameProperties.tmdbId.shouldBe(testCase.expectedTmdbId, "TMDB ID mismatch")

        }
    }

    test("UserFile.nameProperties is cached lazily and matches FilePropertiesParser.parse") {
        val file = UserFile(name = "Inception (2010).mkv", path = "")
        val first = file.nameProperties
        val second = file.nameProperties

        first shouldBeSameInstanceAs second
        first shouldBe FilePropertiesParser.parse(name = file.name, realPath = file.realPath)
    }
})
