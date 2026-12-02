package com.bastiensabos.betterhusband.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bastiensabos.betterhusband.data.local.entity.CareModeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CareModeDao {
    @Query("SELECT * FROM care_mode WHERE id = 1")
    fun observe(): Flow<CareModeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CareModeEntity)

    @Query("DELETE FROM care_mode")
    suspend fun deleteAll()
}
