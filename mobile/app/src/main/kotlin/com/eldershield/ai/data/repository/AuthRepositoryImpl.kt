package com.eldershield.ai.data.repository

import com.eldershield.ai.core.AppError
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.core.network.safeApiCall
import com.eldershield.ai.data.local.preferences.SessionRepository
import com.eldershield.ai.data.remote.api.AuthApi
import com.eldershield.ai.data.remote.dto.AuthResponseDto
import com.eldershield.ai.data.remote.dto.LoginRequestDto
import com.eldershield.ai.data.remote.dto.PasswordResetConfirmRequestDto
import com.eldershield.ai.data.remote.dto.PasswordResetRequestDto
import com.eldershield.ai.data.remote.dto.RegisterRequestDto
import com.eldershield.ai.data.remote.dto.RequestOtpRequestDto
import com.eldershield.ai.data.remote.dto.UpdateProfileRequestDto
import com.eldershield.ai.data.remote.dto.UserProfileDto
import com.eldershield.ai.data.remote.dto.VerifyOtpRequestDto
import com.eldershield.ai.domain.model.User
import com.eldershield.ai.domain.repository.AuthRepository
import com.eldershield.ai.domain.repository.OtpRequestInfo
import com.eldershield.ai.domain.repository.PasswordResetRequestInfo
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: AuthApi,
    private val session: SessionRepository,
) : AuthRepository {

    // -------- Phone-OTP --------

    override suspend fun requestOtp(phone: String): Outcome<OtpRequestInfo> =
        when (val r = safeApiCall { api.requestOtp(RequestOtpRequestDto(phone)) }) {
            is Outcome.Success -> Outcome.Success(
                OtpRequestInfo(r.data.expiresInSeconds, r.data.cooldownSeconds)
            )
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun verifyOtp(phone: String, otp: String): Outcome<User> =
        when (val r = safeApiCall { api.verifyOtp(VerifyOtpRequestDto(phone, otp)) }) {
            is Outcome.Success -> Outcome.Success(persistAndReturn(r.data))
            is Outcome.Failure -> r.toUserFacing()
        }

    // -------- Email/password --------

    override suspend fun register(email: String, password: String, name: String?): Outcome<User> =
        when (val r = safeApiCall { api.register(RegisterRequestDto(email, password, name)) }) {
            is Outcome.Success -> Outcome.Success(persistAndReturn(r.data))
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun login(email: String, password: String): Outcome<User> =
        when (val r = safeApiCall { api.login(LoginRequestDto(email, password)) }) {
            is Outcome.Success -> Outcome.Success(persistAndReturn(r.data))
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun requestPasswordReset(email: String): Outcome<PasswordResetRequestInfo> =
        when (val r = safeApiCall { api.requestPasswordReset(PasswordResetRequestDto(email)) }) {
            is Outcome.Success -> Outcome.Success(PasswordResetRequestInfo(r.data.expiresInSeconds))
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun confirmPasswordReset(token: String, newPassword: String): Outcome<User> =
        when (val r = safeApiCall { api.confirmPasswordReset(PasswordResetConfirmRequestDto(token, newPassword)) }) {
            is Outcome.Success -> Outcome.Success(persistAndReturn(r.data))
            is Outcome.Failure -> r.toUserFacing()
        }

    // -------- Profile --------

    override suspend fun updateProfile(name: String?): Outcome<User> =
        when (val r = safeApiCall { api.updateProfile(UpdateProfileRequestDto(name)) }) {
            is Outcome.Success -> {
                session.updateProfileCache(r.data.name)
                Outcome.Success(r.data.toDomain())
            }
            is Outcome.Failure -> r.toUserFacing()
        }

    override fun signOut() = session.clear()

    // -------- Helpers --------

    private fun persistAndReturn(dto: AuthResponseDto): User {
        session.saveSession(
            token = dto.accessToken,
            userId = dto.user.userId,
            phone = dto.user.phone,
            email = dto.user.email,
            name = dto.user.name,
        )
        return dto.user.toDomain()
    }

    private fun UserProfileDto.toDomain() = User(userId, phone, email, name)
}

/**
 * Map server 4xx errors into elder-friendly copy. Each auth endpoint has different
 * 400/401 messages — we pass the server's `detail` through for the most useful ones
 * (e.g. "Wrong email or password.") but flatten generic 4xx/5xx into neutral text.
 */
private fun Outcome.Failure.toUserFacing(): Outcome.Failure = when (val e = error) {
    is AppError.Server -> when (e.code) {
        400 -> Outcome.Failure(AppError.Unknown("That didn't work. Please check and try again."))
        401 -> Outcome.Failure(AppError.Unknown("Wrong email or password."))
        409 -> Outcome.Failure(AppError.Unknown("An account with this email already exists. Try signing in."))
        429 -> Outcome.Failure(AppError.Unknown("Please wait a moment before trying again."))
        in 500..599 -> Outcome.Failure(AppError.Unknown("Something went wrong on our side. Please try again."))
        else -> this
    }
    else -> this
}
