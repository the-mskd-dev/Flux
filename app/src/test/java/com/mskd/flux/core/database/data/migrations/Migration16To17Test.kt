package com.mskd.flux.core.database.data.migrations

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.mskd.flux.core.database.data.FluxDatabase
import com.mskd.flux.core.database.data.getRoomDatabase
import com.mskd.flux.core.database.data.mappers.toDomain
import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.Status
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/**
 * Upgrade of a version 16 database, created from its exported schema, by the real Room database and its migrations.
 */
class Migration16To17Test : FunSpec({

    lateinit var file: File

    beforeTest { file = File.createTempFile("flux", ".db").apply { delete() } }
    afterTest { file.delete() }

    /** Tables and Room identity of the exported schema [version], with its user version. */
    fun createDatabase(version: Int, rows: List<String>) {
        val schema = javaClass.classLoader!!
            .getResource("com.mskd.flux.core.database.data.FluxDatabase/$version.json")!!
            .readText()
            .let { Json.parseToJsonElement(it).jsonObject["database"]!!.jsonObject }
        val entities = schema["entities"]!!.jsonArray.map { it.jsonObject }
        val queries = entities.flatMap { entity ->
            val table = entity["tableName"]!!.jsonPrimitive.content
            val indices = entity["indices"]?.jsonArray.orEmpty().map { it.jsonObject["createSql"]!!.jsonPrimitive.content }
            (listOf(entity["createSql"]!!.jsonPrimitive.content) + indices).map { it.replace("\${TABLE_NAME}", table) }
        } + schema["setupQueries"]!!.jsonArray.map { it.jsonPrimitive.content }

        BundledSQLiteDriver().open(file.absolutePath).use { connection ->
            (queries + rows).forEach { connection.execSQL(it) }
            connection.execSQL("PRAGMA user_version = $version")
        }
    }

    fun openDatabase(): FluxDatabase {
        val context = mockk<Context>(relaxed = true) { every { getDatabasePath(any()) } returns file }
        return getRoomDatabase(Room.databaseBuilder(context, FluxDatabase::class.java, file.name))
    }

    test("existing media durations are converted from minutes to milliseconds and user state is preserved") {

        // Given
        createDatabase(
            version = 16,
            rows = listOf(
                """
                INSERT INTO artworks (id, title, description, imagePath, bannerPath, type, lastModification, isPrivate, nsfw, genreIds, logoPath, manuallyIdentified)
                VALUES (27205, 'Inception', 'A thief', '/poster.jpg', '/backdrop.jpg', 'MOVIE', 1000, 0, 0, '28', '/logo.png', 0),
                       (${Artwork.UNKNOWN_ID}, 'Unknown', '', '', '', 'SHOW', 1000, 0, 0, '', NULL, 0)
                """.trimIndent(),
                """
                INSERT INTO medias (id, artworkId, type, title, releaseDateString, description, voteAverage, voteCount, duration, currentTime, status, number, season, imagePath, name, addedDateTime, path, realPath, source, parentDocId)
                VALUES (27205, 27205, 'MOVIE', 'Inception', '2010-07-16', 'Desc', 8.8, 1000, 148, 0, 'TO_WATCH', NULL, NULL, NULL, 'Inception.mkv', 100, '/movies/inception.mkv', '', 'LOCAL', NULL),
                       (-101, ${Artwork.UNKNOWN_ID}, 'SHOW', 'Long clip', '', '', 0.0, 0, 10, 0, 'TO_WATCH', -1, -1, '', 'long.mp4', 200, '/movies/long.mp4', '', 'LOCAL', NULL),
                       (-102, ${Artwork.UNKNOWN_ID}, 'SHOW', 'Short clip', '', '', 0.0, 0, 0, 5000, 'IS_WATCHING', -1, -1, '', 'short.mp4', 300, '/movies/short.mp4', '', 'LOCAL', NULL)
                """.trimIndent(),
            )
        )

        // When
        val database = openDatabase()
        val medias = database.mediasDao().getAll().map { it.toDomain() }.associateBy { it.file.name }
        database.close()

        // Then
        medias["Inception.mkv"]?.duration shouldBe 8_880_000L
        medias["long.mp4"]?.duration shouldBe 600_000L
        medias["short.mp4"]?.let { short ->
            short.duration shouldBe 0L
            short.currentTime shouldBe 5_000L
            short.status shouldBe Status.IS_WATCHING
            short.file.path shouldBe "/movies/short.mp4"
        }

    }

})
