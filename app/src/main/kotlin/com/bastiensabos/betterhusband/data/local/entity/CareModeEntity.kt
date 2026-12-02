package com.bastiensabos.betterhusband.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** « Quand l'autre est malade » : une seule ligne, le jour où le mode a commencé. Reste sur ce téléphone. */
@Entity(tableName = "care_mode")
data class CareModeEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "started_on") val startedOn: LocalDate,
) {
    companion object {
        const val SINGLE_ROW_ID = 1
    }
}
