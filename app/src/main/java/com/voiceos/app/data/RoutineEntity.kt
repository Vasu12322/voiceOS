package com.voiceos.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    /** Pipe-separated command strings, e.g. "vibrate mode|set timer for 25 minutes" */
    val stepsPipeSeparated: String
)
