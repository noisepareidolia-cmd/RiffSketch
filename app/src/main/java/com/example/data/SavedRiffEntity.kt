package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_riffs")
data class SavedRiffEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val bpm: Int,
    val tuningName: String,
    val barsCount: Int,
    val payloadJson: String,
    val isDraft: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)
