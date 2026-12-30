package com.mskd.flux.core.database.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mskd.flux.core.database.data.model.WatchRecordEntity

@Dao
interface WatchRecordDao {

    // REPLACE rather than @Upsert: Room's upsert fallback does not recognise the constraint error of the bundled driver
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(records: List<WatchRecordEntity>)

    @Query("SELECT * FROM watch_records WHERE `key` IN (:keys)")
    suspend fun getByKeys(keys: List<String>): List<WatchRecordEntity>

    @Query("DELETE FROM watch_records WHERE `key` IN (:keys)")
    suspend fun deleteByKeys(keys: List<String>)

    @Query("DELETE FROM watch_records WHERE `key` LIKE :prefix || '%'")
    suspend fun deleteByKeyPrefix(prefix: String)

    @Query("DELETE FROM watch_records")
    suspend fun deleteAll()

}
