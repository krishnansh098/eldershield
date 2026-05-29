package com.eldershield.ai.domain.usecase

import com.eldershield.ai.core.AppError
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.UrlScanResult
import com.eldershield.ai.domain.repository.UrlCheckRepository
import javax.inject.Inject

class CheckUrlUseCase @Inject constructor(
    private val repo: UrlCheckRepository,
) {
    suspend operator fun invoke(url: String): Outcome<UrlScanResult> {
        val trimmed = url.trim()
        if (trimmed.length < 3) {
            return Outcome.Failure(AppError.Unknown("Please paste a longer link."))
        }
        if (trimmed.length > 2048) {
            return Outcome.Failure(AppError.Unknown("That link is too long. Please paste just the address."))
        }
        return repo.check(trimmed)
    }
}
