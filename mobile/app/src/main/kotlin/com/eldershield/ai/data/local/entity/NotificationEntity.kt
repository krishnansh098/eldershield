package com.eldershield.ai.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["createdAtEpochMs"]), Index(value = ["isRead"])],
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,                     // "guardian_alert" | "scan_result" | "system"
    val title: String,
    val body: String,
    val deeplink: String? = null,         // optional eldershield://... URI
    val createdAtEpochMs: Long,
    val isRead: Boolean = false,
    val sourceRefId: Long? = null,        // for guardian_alert: the server alert id
    val severity: String? = null,         // SAFE | SUSPICIOUS | SCAM | (null)
)
