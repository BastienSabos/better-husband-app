package com.bastiensabos.betterhusband.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bastiensabos.betterhusband.data.local.entity.PaperEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaperDao {
    @Query("SELECT * FROM paper ORDER BY due_on, id")
    fun observeAll(): Flow<List<PaperEntity>>

    /** Retourne l'identifiant de la ligne (créée ou remplacée). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PaperEntity): Long

    @Query("DELETE FROM paper WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM paper")
    suspend fun deleteAll()
}
