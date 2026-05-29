package com.eldershield.ai.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scans")
data class ScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val classification: String,
    val confidence: Double,
    val reasonsJson: String,
    val safeAction: String,
    val scannedAtEpochMs: Long,
)
