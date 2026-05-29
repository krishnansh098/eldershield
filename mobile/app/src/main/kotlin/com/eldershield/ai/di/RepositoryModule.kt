package com.eldershield.ai.di

import com.eldershield.ai.data.repository.AuthRepositoryImpl
import com.eldershield.ai.data.repository.DetectionRepositoryImpl
import com.eldershield.ai.data.repository.GuardianRepositoryImpl
import com.eldershield.ai.data.repository.NotificationRepositoryImpl
import com.eldershield.ai.data.repository.UrlCheckRepositoryImpl
import com.eldershield.ai.domain.repository.AuthRepository
import com.eldershield.ai.domain.repository.DetectionRepository
import com.eldershield.ai.domain.repository.GuardianRepository
import com.eldershield.ai.domain.repository.NotificationRepository
import com.eldershield.ai.domain.repository.UrlCheckRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindDetectionRepository(impl: DetectionRepositoryImpl): DetectionRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUrlCheckRepository(impl: UrlCheckRepositoryImpl): UrlCheckRepository

    @Binds
    @Singleton
    abstract fun bindGuardianRepository(impl: GuardianRepositoryImpl): GuardianRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository
}
