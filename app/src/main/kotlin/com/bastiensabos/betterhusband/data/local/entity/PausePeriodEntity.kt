package com.bastiensabos.betterhusband.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Une pause de l'appli (mode pause). Gardée pour que la série enjambe ces jours-là. */
@Entity(tableName = "pause_period")
data class PausePeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "started_on") val startedOn: LocalDate,
    @ColumnInfo(name = "until") val until: LocalDate,
)
