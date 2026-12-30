package com.mskd.flux.core.database.data.migrations

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.mskd.flux.core.database.data.FluxDatabase
import com.mskd.flux.core.database.data.getRoomDatabase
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
 * Upgrade of a version 17 database, created from its exported schema, by the real Room database and its migrations.
 */
class Migration17To18Test : FunSpec({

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

    test("the Status and Progress of every Media, identified or of the Unknown Artwork, become Watch records, so none is lost") {

        // Given
        createDatabase(
            version = 17,
            rows = listOf(
                """
                INSERT INTO artworks (id, title, description, imagePath, bannerPath, type, lastModification, isPrivate, nsfw, genreIds, logoPath, manuallyIdentified)
                VALUES (27205, 'Inception', 'A thief', '/poster.jpg', '/backdrop.jpg', 'MOVIE', 1000, 0, 0, '28', '/logo.png', 0),
                       (${Artwork.UNKNOWN_ID}, 'Unknown', '', '', '', 'SHOW', 1000, 0, 0, '', NULL, 0)
                """.trimIndent(),
                """
                INSERT INTO medias (id, artworkId, type, title, releaseDateString, description, voteAverage, voteCount, duration, currentTime, status, number, season, imagePath, name, addedDateTime, path, realPath, source, parentDocId)
                VALUES (27205, 27205, 'MOVIE', 'Inception', '2010-07-16', 'Desc', 8.8, 1000, 8880000, 5000, 'IS_WATCHING', NULL, NULL, NULL, 'Inception.mkv', 100, '/movies/inception.mkv', '', 'LOCAL', NULL),
                       (-101, ${Artwork.UNKNOWN_ID}, 'SHOW', 'Clip', '', '', 0.0, 0, 0, 9000, 'IS_WATCHING', -1, -1, '', 'clip.mp4', 200, '/movies/clip.mp4', '', 'LOCAL', NULL)
                """.trimIndent(),
            )
        )

        // When
        val database = openDatabase()
        val records = database.watchRecordDao().getByKeys(listOf("27205:27205", "file:clip.mp4"))
        val medias = database.mediasDao().getAll()
        database.close()

        // Then
        records.map { Triple(it.key, it.status, it.currentTime) } shouldBe listOf(
            Triple("27205:27205", Status.IS_WATCHING, 5_000L),
            Triple("file:clip.mp4", Status.IS_WATCHING, 9_000L),
        )
        medias.size shouldBe 2

    }

})
