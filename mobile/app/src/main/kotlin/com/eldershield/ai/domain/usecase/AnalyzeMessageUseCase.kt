package com.eldershield.ai.domain.usecase

import com.eldershield.ai.core.AppError
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.ScanResult
import com.eldershield.ai.domain.repository.DetectionRepository
import javax.inject.Inject

class AnalyzeMessageUseCase @Inject constructor(
    private val repository: DetectionRepository,
) {
    suspend operator fun invoke(text: String, sender: String? = null): Outcome<ScanResult> {
        val trimmedText = text.trim()
        if (trimmedText.length < 3) {
            return Outcome.Failure(AppError.Unknown("Please paste a longer message."))
        }
        if (trimmedText.length > 4000) {
            return Outcome.Failure(AppError.Unknown("Message is too long. Please paste a smaller portion."))
        }
        val trimmedSender = sender?.trim()?.takeIf { it.isNotEmpty() }
        return repository.analyze(trimmedText, trimmedSender)
    }
}
