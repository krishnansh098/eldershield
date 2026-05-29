package com.eldershield.ai.data.repository

import com.eldershield.ai.data.local.dao.NotificationDao
import com.eldershield.ai.data.local.entity.NotificationEntity
import com.eldershield.ai.domain.model.Notification
import com.eldershield.ai.domain.model.NotificationType
import com.eldershield.ai.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val dao: NotificationDao,
) : NotificationRepository {

    override fun observeRecent(limit: Int): Flow<List<Notification>> =
        dao.observeRecent(limit).map { rows -> rows.map { it.toDomain() } }

    override fun observeUnreadCount(): Flow<Int> = dao.observeUnreadCount()

    override suspend fun record(
        type: NotificationType,
        title: String,
        body: String,
        deeplink: String?,
        sourceRefId: Long?,
        severity: String?,
    ): Long = dao.insert(
        NotificationEntity(
            type = type.wire(),
            title = title,
            body = body,
            deeplink = deeplink,
            createdAtEpochMs = System.currentTimeMillis(),
            isRead = false,
            sourceRefId = sourceRefId,
            severity = severity,
        )
    )

    override suspend fun existsForRef(type: NotificationType, refId: Long): Boolean =
        dao.existsForRef(type.wire(), refId)

    override suspend fun markRead(id: Long) { dao.markRead(id) }
    override suspend fun markAllRead() { dao.markAllRead() }
    override suspend fun delete(id: Long) { dao.delete(id) }
    override suspend fun clearAll() { dao.clear() }

    private fun NotificationType.wire(): String = when (this) {
        NotificationType.GUARDIAN_ALERT -> "guardian_alert"
        NotificationType.SCAN_RESULT    -> "scan_result"
        NotificationType.SYSTEM         -> "system"
    }

    private fun NotificationEntity.toDomain(): Notification = Notification(
        id = id,
        type = when (type) {
            "guardian_alert" -> NotificationType.GUARDIAN_ALERT
            "scan_result"    -> NotificationType.SCAN_RESULT
            else             -> NotificationType.SYSTEM
        },
        title = title,
        body = body,
        deeplink = deeplink,
        createdAt = Instant.ofEpochMilli(createdAtEpochMs),
        isRead = isRead,
        sourceRefId = sourceRefId,
        severity = severity,
    )
}
