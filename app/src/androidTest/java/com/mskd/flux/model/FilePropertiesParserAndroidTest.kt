package com.mskd.flux.model

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import com.mskd.flux.core.model.files.FileProperties
import com.mskd.flux.core.model.files.FilePropertiesParser
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/**
 * Verifies that [FilePropertiesParser] regexes compile and match on Android's ICU regex engine,
 * which is stricter than the desktop JVM engine used by host unit tests.
 */
@RunWith(AndroidJUnit4::class)
@SmallTest
class FilePropertiesParserAndroidTest {

    @Test
    fun parsesTmdbIdTagUnderAndroidIcuRegex() {
        val result = FilePropertiesParser.parse("Dune {tmdb-438631} (2021).mkv")

        assertEquals(
            result,
            FileProperties(title = "dune", year = 2021, tmdbId = 438631L),
        )
    }

    @Test
    fun parsesBracketedTagsAndYearUnderAndroidIcuRegex() {
        val result = FilePropertiesParser.parse("[SubsPlease] Akira [1988] [1080p].mkv")

        assertEquals(
            result,
            FileProperties(title = "akira", year = 1988),
        )
    }

    @Test
    fun parsesEpisodeWithFolderTmdbIdUnderAndroidIcuRegex() {
        val result = FilePropertiesParser.parse(
            name = "Breaking Bad S01E02.mkv",
            realPath = "Shows/Breaking Bad {tmdb-1396}/Breaking Bad S01E02.mkv",
        )

        assertEquals(
            result,
            FileProperties(title = "breaking bad", season = 1, episode = 2, tmdbId = 1396L),
        )
    }
}
