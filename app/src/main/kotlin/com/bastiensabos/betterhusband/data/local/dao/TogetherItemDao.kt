package com.bastiensabos.betterhusband.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bastiensabos.betterhusband.data.local.entity.TogetherItemEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TogetherItemDao {
    @Query("SELECT * FROM together_item ORDER BY id")
    fun observeAll(): Flow<List<TogetherItemEntity>>

    @Query("SELECT text FROM together_item")
    suspend fun texts(): List<String>

    @Query("SELECT text FROM together_item WHERE id != :id")
    suspend fun textsExcept(id: Long): List<String>

    /** Retourne l'identifiant de la ligne (créée ou remplacée). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TogetherItemEntity): Long

    @Query("UPDATE together_item SET done_on = :doneOn, memory = :memory WHERE id = :id")
    suspend fun setDone(
        id: Long,
        doneOn: LocalDate?,
        memory: String,
    )

    @Query("DELETE FROM together_item WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM together_item")
    suspend fun deleteAll()
}
