package com.bastiensabos.betterhusband.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bastiensabos.betterhusband.data.local.entity.TalkPrepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TalkPrepDao {
    /** Les discussions à venir d'abord, la plus récente en tête ; celles qui ont eu lieu ensuite. */
    @Query("SELECT * FROM talk_prep ORDER BY done, created_at DESC, id DESC")
    fun observeAll(): Flow<List<TalkPrepEntity>>

    @Query("SELECT * FROM talk_prep WHERE id = :id")
    suspend fun findById(id: Long): TalkPrepEntity?

    /** Retourne l'identifiant de la ligne (créée ou remplacée). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TalkPrepEntity): Long

    @Query("DELETE FROM talk_prep WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM talk_prep")
    suspend fun deleteAll()
}
