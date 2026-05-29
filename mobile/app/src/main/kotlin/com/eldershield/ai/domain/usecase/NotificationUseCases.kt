package com.eldershield.ai.domain.usecase

import com.eldershield.ai.domain.model.Notification
import com.eldershield.ai.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveNotificationsUseCase @Inject constructor(private val repo: NotificationRepository) {
    operator fun invoke(limit: Int = 200): Flow<List<Notification>> = repo.observeRecent(limit)
}

class ObserveUnreadNotificationCountUseCase @Inject constructor(private val repo: NotificationRepository) {
    operator fun invoke(): Flow<Int> = repo.observeUnreadCount()
}

class MarkNotificationReadUseCase @Inject constructor(private val repo: NotificationRepository) {
    suspend operator fun invoke(id: Long) = repo.markRead(id)
}

class MarkAllNotificationsReadUseCase @Inject constructor(private val repo: NotificationRepository) {
    suspend operator fun invoke() = repo.markAllRead()
}

class ClearNotificationsUseCase @Inject constructor(private val repo: NotificationRepository) {
    suspend operator fun invoke() = repo.clearAll()
}
