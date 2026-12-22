package com.voiceos.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "command_history")
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recognizedText: String,
    val detectedLanguage: String,
    val actionName: String,
    val executionResult: String,
    val isSuccess: Boolean,
    val timestampMillis: Long = System.currentTimeMillis()
)
