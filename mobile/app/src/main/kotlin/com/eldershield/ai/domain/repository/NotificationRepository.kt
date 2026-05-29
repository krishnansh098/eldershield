package com.eldershield.ai.domain.repository

import com.eldershield.ai.domain.model.Notification
import com.eldershield.ai.domain.model.NotificationType
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun observeRecent(limit: Int = 200): Flow<List<Notification>>
    fun observeUnreadCount(): Flow<Int>

    suspend fun record(
        type: NotificationType,
        title: String,
        body: String,
        deeplink: String? = null,
        sourceRefId: Long? = null,
        severity: String? = null,
    ): Long

    suspend fun existsForRef(type: NotificationType, refId: Long): Boolean

    suspend fun markRead(id: Long)
    suspend fun markAllRead()
    suspend fun delete(id: Long)
    suspend fun clearAll()
}
