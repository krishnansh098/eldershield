package com.eldershield.ai.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// -------- Phone-OTP path --------

@Serializable
data class RequestOtpRequestDto(val phone: String)

@Serializable
data class RequestOtpResponseDto(
    val ok: Boolean,
    @SerialName("expires_in_seconds") val expiresInSeconds: Int,
    @SerialName("cooldown_seconds") val cooldownSeconds: Int,
)

@Serializable
data class VerifyOtpRequestDto(val phone: String, val otp: String)

// -------- Email/password path --------

@Serializable
data class RegisterRequestDto(
    val email: String,
    val password: String,
    val name: String? = null,
)

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
)

@Serializable
data class PasswordResetRequestDto(val email: String)

@Serializable
data class PasswordResetConfirmRequestDto(val token: String, val password: String)

@Serializable
data class PasswordResetResponseDto(
    val ok: Boolean,
    @SerialName("expires_in_seconds") val expiresInSeconds: Int,
)

@Serializable
data class UpdateProfileRequestDto(val name: String? = null)

// -------- Profile + unified auth response --------

@Serializable
data class UserProfileDto(
    @SerialName("user_id") val userId: String,
    val phone: String? = null,
    val email: String? = null,
    val name: String? = null,
)

/** Returned by both /verify-otp, /register, /login, /password-reset/confirm. */
@Serializable
data class AuthResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "Bearer",
    val user: UserProfileDto,
)

/** Legacy alias kept while the OTP-screen code still uses this type name. */
typealias VerifyOtpResponseDto = AuthResponseDto
