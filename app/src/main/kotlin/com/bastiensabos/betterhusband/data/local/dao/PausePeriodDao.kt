package com.bastiensabos.betterhusband.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bastiensabos.betterhusband.data.local.entity.PausePeriodEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PausePeriodDao {
    @Query("SELECT * FROM pause_period ORDER BY started_on, id")
    fun observeAll(): Flow<List<PausePeriodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PausePeriodEntity): Long

    @Query("DELETE FROM pause_period WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM pause_period")
    suspend fun deleteAll()
}
