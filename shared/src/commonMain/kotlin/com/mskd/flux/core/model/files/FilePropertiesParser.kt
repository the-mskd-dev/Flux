package com.mskd.flux.core.model.files

import okio.Path.Companion.toPath

object FilePropertiesParser {

    private val SEASON_EPISODE_PATTERNS = listOf(
        Regex("s(\\d{1,2})[ ._-]*e(\\d{1,4})", RegexOption.IGNORE_CASE),
        Regex("(\\d{1,2})x(\\d{1,4})", RegexOption.IGNORE_CASE),
        Regex("se(\\d{1,2})[ ._-]*ep(\\d{1,4})", RegexOption.IGNORE_CASE),
        Regex("season[ ._-]*(\\d{1,2})[ ._-]*episode[ ._-]*(\\d{1,4})", RegexOption.IGNORE_CASE),
    )

    private val EPISODE_ONLY_PATTERNS = listOf(
        Regex("^ep(?:isode)?[ .]*(\\d{1,4})$", RegexOption.IGNORE_CASE), // episode 02 / episode2 / ep2
        Regex("^e(\\d{1,4})$", RegexOption.IGNORE_CASE),                 // e02
        Regex("^(\\d{1,4})$"),                                           // 02
    )

    private val SEASON_ONLY_PATTERNS = listOf(
        Regex("^season[ .]*(\\d{1,2})$", RegexOption.IGNORE_CASE),
        Regex("^s ?(\\d{1,2})$", RegexOption.IGNORE_CASE),
        Regex("^(\\d{1,2})$"),
    )

    private val YEAR_PATTERN = Regex(
        "\\((\\d{4})\\)|\\[((?:19|20)\\d{2})\\]|(?:^|[ ._-])(\\d{4})(?=[ ._-]|$)"
    )

    private val SQUARE_BRACKETS = Regex("^\\s*\\[[^\\]]*\\]|\\[(?!(?:19|20)\\d{2}\\])[^\\]]*\\]")

    private val BRACKET_CHARS = Regex("[\\[\\]]")

    private val NUMERIC_ONLY = Regex("^\\d+$")

    private val RELEASE_TAG_BOUNDARY = Regex(
        "(?i)[ ._-](?:multi|vostfr|truefrench|vff?\\d?|french|\\d{3,4}p|4k|" +
            "web-?dl|webrip|bluray|bdrip|dvdrip|hdtv|hdlight|" +
            "x264|x265|h26[45]|hevc|aac\\d?|dts|ac3)\\b"
    )

    private val NON_TITLE_FOLDERS = setOf("movies", "movie", "download", "downloads", "flux")

    private val TMDB_ID_PATTERN = Regex("\\{tmdb-(\\d+)\\}", RegexOption.IGNORE_CASE)

    private val MULTI_SPACE = Regex(" +")

    private val SEPARATORS = Regex("[-_. ]+")

    fun parse(name: String, realPath: String = ""): FileProperties {
        val properties = extractFromName(name)
            ?: extractFromPath(realPath)
            ?: extractFallback(name)
        // The ID of the file name has priority over the ID of the folder name
        val tmdbId = findTmdbId(name) ?: extractTmdbIdFromPath(realPath)
        return properties.copy(tmdbId = tmdbId)
    }

    private fun stripExtension(filename: String): String =
        filename.substringBeforeLast('.', filename)

    private fun findTmdbId(text: String): Long? =
        TMDB_ID_PATTERN.find(text)?.groupValues?.get(1)?.toLongOrNull()

    private fun removeTmdbId(text: String): String =
        text.replace(TMDB_ID_PATTERN, " ").replace(MULTI_SPACE, " ").trim()

    private fun cleanBrackets(text: String): String =
        text.replace(SQUARE_BRACKETS, " ").replace(MULTI_SPACE, " ").trim()

    private fun cleanSegment(text: String): String =
        removeTmdbId(cleanBrackets(text))

    private fun findSeasonEpisodeWithRange(text: String): Pair<MatchResult, Pair<Int, Int>>? {
        for (pattern in SEASON_EPISODE_PATTERNS) {
            val match = pattern.find(text) ?: continue
            val season = match.groupValues[1].toIntOrNull() ?: continue
            val episode = match.groupValues[2].toIntOrNull() ?: continue
            return match to (season to episode)
        }
        return null
    }

    private fun findSeasonEpisode(text: String): Pair<Int, Int>? =
        findSeasonEpisodeWithRange(text)?.second

    private fun findSeason(folderName: String): Int? {
        val trimmed = folderName.trim()
        for (pattern in SEASON_ONLY_PATTERNS) {
            val match = pattern.matchEntire(trimmed) ?: continue
            return match.groupValues[1].toIntOrNull()
        }
        return null
    }

    private fun extractTitleAndYear(raw: String): Pair<String, Int?> {
        val boundaryMatch = RELEASE_TAG_BOUNDARY.find(raw)
        val relevant = if (boundaryMatch != null) raw.substring(0, boundaryMatch.range.first) else raw

        val yearMatch = YEAR_PATTERN.find(relevant)?.takeIf { it.range.first > 0 }
        val year = yearMatch?.let {
            it.groupValues[1].toIntOrNull()
                ?: it.groupValues[2].toIntOrNull()
                ?: it.groupValues[3].toIntOrNull()
        }
        val titleRaw = if (yearMatch != null) relevant.substring(0, yearMatch.range.first) else relevant

        val title = titleRaw
            .replace(SEPARATORS, " ")
            .trim()
            .lowercase()

        return title to year
    }

    private fun extractFromName(filename: String): FileProperties? {
        val rawWithoutExt = removeTmdbId(stripExtension(filename))
        val cleaned = cleanBrackets(rawWithoutExt)

        val match = findSeasonEpisodeWithRange(cleaned)
        if (match != null) {
            val [matchResult, seasonEpisode] = match
            val prefix = cleaned.substring(0, matchResult.range.first).trimEnd(' ', '.', '_', '-', '(')
            val [title, year] = extractTitleAndYear(prefix)
            if (title.isBlank()) return null
            return FileProperties(title, year, seasonEpisode.first, seasonEpisode.second)
        }

        // If only numeric, maybe a naming by folder
        if (NUMERIC_ONLY.matches(cleaned)) return null

        val [title, year] = extractTitleAndYear(cleaned)
        if (title.isNotBlank() && !('[' in rawWithoutExt && YEAR_PATTERN.matches(cleaned))) {
            return FileProperties(title, year)
        }

        // Fallback for bracket-only movie titles like "[REC].mkv" or "[REC] (2007).mkv"
        if ('[' in rawWithoutExt) {
            val unwrapped = rawWithoutExt.replace(BRACKET_CHARS, " ")
            val [fallbackTitle, fallbackYear] = extractTitleAndYear(unwrapped)
            if (fallbackTitle.isNotBlank()) return FileProperties(fallbackTitle, fallbackYear)
        }

        return null
    }

    /**
     * Last resort when neither the name nor the path gives a title (ex: "{tmdb-1399} S01E02.mkv"):
     * the season and the episode are kept, otherwise an episode would be taken for a movie.
     */
    private fun extractFallback(filename: String): FileProperties {
        val rawWithoutExt = removeTmdbId(stripExtension(filename))
        val cleaned = cleanBrackets(rawWithoutExt)
        val seasonEpisode = findSeasonEpisode(cleaned)
        if (seasonEpisode != null) {
            return FileProperties(title = "", season = seasonEpisode.first, episode = seasonEpisode.second)
        }
        val fallbackSource = cleaned
            .ifBlank { rawWithoutExt.replace(BRACKET_CHARS, " ") }
            .ifBlank { filename }
        return FileProperties(
            title = fallbackSource.replace(SEPARATORS, " ").trim().lowercase()
        )
    }

    /**
     * The TMDB ID of a path is the one of its title folder: the parent folder, or the grandparent
     * if the parent is a season folder.
     */
    private fun extractTmdbIdFromPath(path: String): Long? {
        val segments = path.toPath().segments
        val parentFolder = segments.getOrNull(segments.size - 2) ?: return null
        val titleFolder = if (findSeason(parentFolder) != null) segments.getOrNull(segments.size - 3) else parentFolder
        return titleFolder?.let { findTmdbId(it) }
    }

    private fun extractFromPath(path: String): FileProperties? {
        val segments = path.toPath().segments
        val lastSegment = segments.lastOrNull() ?: return null
        val filename = cleanSegment(stripExtension(lastSegment))

        // 1. Season + episode in the filename
        findSeasonEpisode(filename)?.let { (season, episode) ->
            val titleSegment = segments.getOrNull(segments.size - 2)
                ?.takeUnless { it.lowercase() in NON_TITLE_FOLDERS }
                ?: return null
            val [title, year] = extractTitleAndYear(cleanSegment(titleSegment))
            return FileProperties(title, year, season, episode)
        }

        // 2. Episode only -> need season in the parent folder; if none, it's a movie
        for (pattern in EPISODE_ONLY_PATTERNS) {
            val episodeMatch = pattern.matchEntire(filename) ?: continue
            val episode = episodeMatch.groupValues[1].toIntOrNull() ?: continue

            val parentFolder = segments.getOrNull(segments.size - 2)
            val season = parentFolder?.let { findSeason(it) } ?: break

            val titleSegment = segments.getOrNull(segments.size - 3) ?: return null
            val [title, year] = extractTitleAndYear(cleanSegment(titleSegment))
            return FileProperties(title, year, season, episode)
        }

        // 3. No episode -> movie
        if (NUMERIC_ONLY.matches(filename)) {
            return FileProperties(title = filename)
        }

        val parentFolder = segments.getOrNull(segments.size - 2) ?: return null
        val [title, year] = extractTitleAndYear(cleanSegment(parentFolder))
        if (title.isBlank()) {
            val [fileTitle, fileYear] = extractTitleAndYear(filename)
            return FileProperties(fileTitle, fileYear)
        }
        return FileProperties(title, year)
    }
}
