package com.bastiensabos.betterhusband.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Lettre pour plus tard. Pas de colonnes de synchro : elle reste sur ce téléphone, même en duo. */
@Entity(tableName = "letter")
data class LetterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "body") val body: String,
    @ColumnInfo(name = "written_on") val writtenOn: LocalDate,
    @ColumnInfo(name = "open_on") val openOn: LocalDate,
    @ColumnInfo(name = "opened_on") val openedOn: LocalDate?,
)
