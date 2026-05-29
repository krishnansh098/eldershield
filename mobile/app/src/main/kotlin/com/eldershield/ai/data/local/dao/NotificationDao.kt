package com.eldershield.ai.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.eldershield.ai.data.local.entity.NotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(n: NotificationEntity): Long

    @Query("SELECT * FROM notifications ORDER BY createdAtEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long): Int

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead(): Int

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("DELETE FROM notifications")
    suspend fun clear(): Int

    /** Used to dedupe system-tray firings for the same server alert id. */
    @Query("SELECT EXISTS(SELECT 1 FROM notifications WHERE type = :type AND sourceRefId = :refId)")
    suspend fun existsForRef(type: String, refId: Long): Boolean
}
