package com.bastiensabos.betterhusband.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Discussion préparée : sans colonnes de synchro, car elle ne quitte jamais le téléphone (pas même en duo). */
@Entity(tableName = "talk_prep")
data class TalkPrepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "topic") val topic: String,
    @ColumnInfo(name = "feeling") val feeling: String,
    @ColumnInfo(name = "need") val need: String,
    @ColumnInfo(name = "request") val request: String,
    @ColumnInfo(name = "moment") val moment: String,
    /** Millisecondes depuis l'epoch UTC. */
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "done") val done: Boolean,
)
