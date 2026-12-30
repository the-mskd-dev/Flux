package com.mskd.flux.core.database.data.migrations

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.mskd.flux.core.model.artwork.Artwork

/** Creates the Watch records, from the Status and Progress already saved on the Media of the identified Artwork. */
val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `watch_records` (`key` TEXT NOT NULL, `status` TEXT NOT NULL, `currentTime` INTEGER NOT NULL, PRIMARY KEY(`key`))")
        connection.execSQL(
            """
            INSERT OR REPLACE INTO watch_records (`key`, status, currentTime)
            SELECT artworkId || ':' || id, status, currentTime FROM medias
            WHERE artworkId != ${Artwork.UNKNOWN_ID} AND (status != 'TO_WATCH' OR currentTime != 0)
            """.trimIndent()
        )
    }
}
