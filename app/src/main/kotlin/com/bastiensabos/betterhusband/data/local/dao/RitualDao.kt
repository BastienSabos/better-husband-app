package com.bastiensabos.betterhusband.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bastiensabos.betterhusband.data.local.entity.RitualEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface RitualDao {
    @Query("SELECT * FROM ritual ORDER BY id")
    fun observeAll(): Flow<List<RitualEntity>>

    @Query("SELECT title FROM ritual")
    suspend fun titles(): List<String>

    @Query("SELECT title FROM ritual WHERE id != :id")
    suspend fun titlesExcept(id: Long): List<String>

    /** Retourne l'identifiant de la ligne (créée ou remplacée). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RitualEntity): Long

    @Query("UPDATE ritual SET last_done_on = :date WHERE id = :id")
    suspend fun setLastDone(
        id: Long,
        date: LocalDate?,
    )

    @Query("DELETE FROM ritual WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM ritual")
    suspend fun deleteAll()
}
