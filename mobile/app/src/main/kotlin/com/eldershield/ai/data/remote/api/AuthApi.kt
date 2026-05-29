package com.eldershield.ai.data.remote.api

import com.eldershield.ai.data.remote.dto.AuthResponseDto
import com.eldershield.ai.data.remote.dto.LoginRequestDto
import com.eldershield.ai.data.remote.dto.PasswordResetConfirmRequestDto
import com.eldershield.ai.data.remote.dto.PasswordResetRequestDto
import com.eldershield.ai.data.remote.dto.PasswordResetResponseDto
import com.eldershield.ai.data.remote.dto.RegisterRequestDto
import com.eldershield.ai.data.remote.dto.RequestOtpRequestDto
import com.eldershield.ai.data.remote.dto.RequestOtpResponseDto
import com.eldershield.ai.data.remote.dto.UpdateProfileRequestDto
import com.eldershield.ai.data.remote.dto.UserProfileDto
import com.eldershield.ai.data.remote.dto.VerifyOtpRequestDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST

interface AuthApi {
    // Phone-OTP
    @POST("api/v1/auth/request-otp")
    suspend fun requestOtp(@Body request: RequestOtpRequestDto): RequestOtpResponseDto

    @POST("api/v1/auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequestDto): AuthResponseDto

    // Email/password
    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): AuthResponseDto

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @POST("api/v1/auth/password-reset")
    suspend fun requestPasswordReset(@Body request: PasswordResetRequestDto): PasswordResetResponseDto

    @POST("api/v1/auth/password-reset/confirm")
    suspend fun confirmPasswordReset(@Body request: PasswordResetConfirmRequestDto): AuthResponseDto

    // Profile
    @GET("api/v1/auth/me")
    suspend fun me(): UserProfileDto

    @HTTP(method = "PATCH", path = "api/v1/auth/me", hasBody = true)
    suspend fun updateProfile(@Body request: UpdateProfileRequestDto): UserProfileDto
}
