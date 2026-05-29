package com.eldershield.ai.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.eldershield.ai.data.local.dao.NotificationDao
import com.eldershield.ai.data.local.dao.ScanDao
import com.eldershield.ai.data.local.entity.NotificationEntity
import com.eldershield.ai.data.local.entity.ScanEntity

@Database(
    entities = [ScanEntity::class, NotificationEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class EldershieldDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao
    abstract fun notificationDao(): NotificationDao
}
