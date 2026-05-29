package com.eldershield.ai.domain.usecase

import android.util.Patterns
import com.eldershield.ai.core.AppError
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.User
import com.eldershield.ai.domain.repository.AuthRepository
import com.eldershield.ai.domain.repository.OtpRequestInfo
import com.eldershield.ai.domain.repository.PasswordResetRequestInfo
import javax.inject.Inject

// -------- Phone-OTP --------

class RequestOtpUseCase @Inject constructor(private val repo: AuthRepository) {
    suspend operator fun invoke(phone: String): Outcome<OtpRequestInfo> {
        val digits = phone.filter { it.isDigit() }
        if (digits.length !in 8..15) {
            return Outcome.Failure(AppError.Unknown("Please enter a valid phone number."))
        }
        return repo.requestOtp(digits)
    }
}

class VerifyOtpUseCase @Inject constructor(private val repo: AuthRepository) {
    suspend operator fun invoke(phone: String, otp: String): Outcome<User> {
        val digits = otp.filter { it.isDigit() }
        if (digits.length !in 4..8) {
            return Outcome.Failure(AppError.Unknown("Please enter the 6-digit code."))
        }
        return repo.verifyOtp(phone.filter { it.isDigit() }, digits)
    }
}

// -------- Email/password --------

class RegisterUseCase @Inject constructor(private val repo: AuthRepository) {
    suspend operator fun invoke(email: String, password: String, name: String?): Outcome<User> {
        val cleanedEmail = email.trim().lowercase()
        if (!isEmailValid(cleanedEmail)) {
            return Outcome.Failure(AppError.Unknown("Please enter a valid email address."))
        }
        if (password.length < 8) {
            return Outcome.Failure(AppError.Unknown("Use a password of at least 8 characters."))
        }
        return repo.register(cleanedEmail, password, name?.trim()?.takeIf { it.isNotEmpty() })
    }
}

class LoginUseCase @Inject constructor(private val repo: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): Outcome<User> {
        val cleanedEmail = email.trim().lowercase()
        if (!isEmailValid(cleanedEmail)) {
            return Outcome.Failure(AppError.Unknown("Please enter a valid email address."))
        }
        if (password.isBlank()) {
            return Outcome.Failure(AppError.Unknown("Please enter your password."))
        }
        return repo.login(cleanedEmail, password)
    }
}

class RequestPasswordResetUseCase @Inject constructor(private val repo: AuthRepository) {
    suspend operator fun invoke(email: String): Outcome<PasswordResetRequestInfo> {
        val cleaned = email.trim().lowercase()
        if (!isEmailValid(cleaned)) {
            return Outcome.Failure(AppError.Unknown("Please enter a valid email address."))
        }
        return repo.requestPasswordReset(cleaned)
    }
}

class ConfirmPasswordResetUseCase @Inject constructor(private val repo: AuthRepository) {
    suspend operator fun invoke(token: String, newPassword: String): Outcome<User> {
        if (token.length < 10) {
            return Outcome.Failure(AppError.Unknown("Please paste the full reset link or code."))
        }
        if (newPassword.length < 8) {
            return Outcome.Failure(AppError.Unknown("Use a password of at least 8 characters."))
        }
        return repo.confirmPasswordReset(token.trim(), newPassword)
    }
}

class UpdateProfileUseCase @Inject constructor(private val repo: AuthRepository) {
    suspend operator fun invoke(name: String?): Outcome<User> {
        val cleaned = name?.trim()?.takeIf { it.isNotEmpty() }
        return repo.updateProfile(cleaned)
    }
}

class SignOutUseCase @Inject constructor(private val repo: AuthRepository) {
    operator fun invoke() = repo.signOut()
}

/** Use Android's built-in email pattern — covers RFC-ish addresses well enough for UI gating. */
private fun isEmailValid(email: String): Boolean =
    email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
