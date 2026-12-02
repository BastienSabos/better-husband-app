package com.bastiensabos.betterhusband.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Chose à faire ensemble. Pas de colonnes de synchro : elle reste sur ce téléphone. */
@Entity(tableName = "together_item")
data class TogetherItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "created_on") val createdOn: LocalDate,
    @ColumnInfo(name = "done_on") val doneOn: LocalDate?,
    @ColumnInfo(name = "memory") val memory: String,
)
