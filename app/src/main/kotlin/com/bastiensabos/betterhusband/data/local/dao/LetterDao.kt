package com.bastiensabos.betterhusband.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bastiensabos.betterhusband.data.local.entity.LetterEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface LetterDao {
    @Query("SELECT * FROM letter ORDER BY open_on, id")
    fun observeAll(): Flow<List<LetterEntity>>

    /** Retourne l'identifiant de la ligne (créée ou remplacée). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LetterEntity): Long

    /** N'ouvre qu'une lettre encore fermée : la date de la première ouverture ne bouge plus. */
    @Query("UPDATE letter SET opened_on = :date WHERE id = :id AND opened_on IS NULL")
    suspend fun markOpened(
        id: Long,
        date: LocalDate,
    )

    @Query("DELETE FROM letter WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM letter")
    suspend fun deleteAll()
}
