package com.bastiensabos.betterhusband.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Papier du foyer et son échéance. Pas de colonnes de synchro : il reste sur ce téléphone. */
@Entity(tableName = "paper")
data class PaperEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "due_on") val dueOn: LocalDate,
    @ColumnInfo(name = "yearly") val yearly: Boolean,
    @ColumnInfo(name = "note") val note: String,
)
