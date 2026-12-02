package com.bastiensabos.betterhusband.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Rituel du couple. Pas de colonnes de synchro : il reste sur ce téléphone. */
@Entity(tableName = "ritual")
data class RitualEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "rhythm") val rhythm: String,
    @ColumnInfo(name = "created_on") val createdOn: LocalDate,
    @ColumnInfo(name = "last_done_on") val lastDoneOn: LocalDate?,
)
