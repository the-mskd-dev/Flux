package com.mskd.flux.core.database.data

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.mskd.flux.core.database.data.dao.ArtworkDao
import com.mskd.flux.core.database.data.dao.DetailsDao
import com.mskd.flux.core.database.data.dao.MediasDao
import com.mskd.flux.core.database.data.dao.SeasonsDao
import com.mskd.flux.core.database.data.dao.WatchRecordDao
import com.mskd.flux.core.database.data.migrations.MIGRATION_16_17
import com.mskd.flux.core.database.data.migrations.MIGRATION_17_18
import com.mskd.flux.core.database.data.migrations.MIGRATION_5_6
import com.mskd.flux.core.database.data.model.ArtworkEntity
import com.mskd.flux.core.database.data.model.GenreEntity
import com.mskd.flux.core.database.data.model.MediaEntity
import com.mskd.flux.core.database.data.model.SeasonEntity
import com.mskd.flux.core.database.data.model.WatchRecordEntity
import com.mskd.flux.features.history.data.dao.HistoryDao
import com.mskd.flux.features.history.data.model.HistoryEntity
import com.mskd.flux.features.people.data.dao.PersonDao
import com.mskd.flux.features.people.data.model.PersonEntity
import com.mskd.flux.features.sources.data.local.SourcesDao
import com.mskd.flux.features.sources.data.local.UserFolderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [
        ArtworkEntity::class,
        SeasonEntity::class,
        MediaEntity::class,
        UserFolderEntity::class,
        GenreEntity::class,
        HistoryEntity::class,
        PersonEntity::class,
        WatchRecordEntity::class
    ],
    version = 19,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10),
        AutoMigration(from = 10, to = 11),
        AutoMigration(from = 11, to = 12),
        AutoMigration(from = 12, to = 13),
        AutoMigration(from = 13, to = 14),
        AutoMigration(from = 14, to = 15),
        AutoMigration(from = 15, to = 16),
        AutoMigration(from = 18, to = 19),
    ]
)
@TypeConverters(Converters::class)
@ConstructedBy(FluxDatabaseConstructor::class)
abstract class FluxDatabase : RoomDatabase() {
    abstract fun artworkDao(): ArtworkDao
    abstract fun mediasDao(): MediasDao
    abstract fun seasonsDao(): SeasonsDao
    abstract fun sourcesDao(): SourcesDao
    abstract fun detailsDao(): DetailsDao
    abstract fun historyDao(): HistoryDao
    abstract fun personDao(): PersonDao
    abstract fun watchRecordDao(): WatchRecordDao
}

expect object FluxDatabaseConstructor : RoomDatabaseConstructor<FluxDatabase> {
    override fun initialize(): FluxDatabase
}

fun getRoomDatabase(
    builder: RoomDatabase.Builder<FluxDatabase>
): FluxDatabase {
    return builder
        .addMigrations(MIGRATION_5_6, MIGRATION_16_17, MIGRATION_17_18)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}