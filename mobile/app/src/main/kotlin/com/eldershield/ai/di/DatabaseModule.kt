package com.eldershield.ai.di

import android.content.Context
import androidx.room.Room
import com.eldershield.ai.data.local.EldershieldDatabase
import com.eldershield.ai.data.local.dao.NotificationDao
import com.eldershield.ai.data.local.dao.ScanDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EldershieldDatabase =
        // NOTE: SQLCipher passphrase wiring lands once we have Firebase Auth UID;
        // for now, plain Room — scan history is local-only and excluded from backup.
        Room.databaseBuilder(context, EldershieldDatabase::class.java, "eldershield.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideScanDao(db: EldershieldDatabase): ScanDao = db.scanDao()

    @Provides
    fun provideNotificationDao(db: EldershieldDatabase): NotificationDao = db.notificationDao()
}
