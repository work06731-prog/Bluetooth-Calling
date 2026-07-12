package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "call_records")
data class CallRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val deviceName: String,
    val deviceAddress: String,
    val timestamp: Long,
    val durationSeconds: Int,
    val isIncoming: Boolean,
    val missed: Boolean = false
)
