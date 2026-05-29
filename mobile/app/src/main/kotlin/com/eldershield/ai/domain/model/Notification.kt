package com.eldershield.ai.domain.model

import java.time.Instant

enum class NotificationType { GUARDIAN_ALERT, SCAN_RESULT, SYSTEM }

data class Notification(
    val id: Long,
    val type: NotificationType,
    val title: String,
    val body: String,
    val deeplink: String?,
    val createdAt: Instant,
    val isRead: Boolean,
    val sourceRefId: Long?,
    val severity: String?,
)
