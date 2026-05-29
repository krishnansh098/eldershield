package com.eldershield.ai.domain.repository

import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.User

interface AuthRepository {
    // Phone-OTP
    suspend fun requestOtp(phone: String): Outcome<OtpRequestInfo>
    suspend fun verifyOtp(phone: String, otp: String): Outcome<User>

    // Email/password
    suspend fun register(email: String, password: String, name: String?): Outcome<User>
    suspend fun login(email: String, password: String): Outcome<User>
    suspend fun requestPasswordReset(email: String): Outcome<PasswordResetRequestInfo>
    suspend fun confirmPasswordReset(token: String, newPassword: String): Outcome<User>

    // Profile
    suspend fun updateProfile(name: String?): Outcome<User>

    fun signOut()
}

data class OtpRequestInfo(
    val expiresInSeconds: Int,
    val cooldownSeconds: Int,
)

data class PasswordResetRequestInfo(
    val expiresInSeconds: Int,
)
