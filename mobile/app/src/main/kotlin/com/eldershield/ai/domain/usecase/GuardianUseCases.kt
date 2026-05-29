package com.eldershield.ai.domain.usecase

import com.eldershield.ai.core.AppError
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.GuardianAlert
import com.eldershield.ai.domain.model.LinkedPerson
import com.eldershield.ai.domain.model.PairCode
import com.eldershield.ai.domain.repository.GuardianRepository
import javax.inject.Inject

class GeneratePairCodeUseCase @Inject constructor(
    private val repo: GuardianRepository,
) {
    suspend operator fun invoke(): Outcome<PairCode> = repo.generatePairCode()
}

class RedeemCodeUseCase @Inject constructor(
    private val repo: GuardianRepository,
) {
    suspend operator fun invoke(code: String): Outcome<String?> {
        val digits = code.filter { it.isDigit() }
        if (digits.length != 6) {
            return Outcome.Failure(AppError.Unknown("Please enter the 6-digit code."))
        }
        return repo.redeem(digits)
    }
}

class ListMyGuardiansUseCase @Inject constructor(
    private val repo: GuardianRepository,
) {
    suspend operator fun invoke(): Outcome<List<LinkedPerson>> = repo.myGuardians()
}

class ListProtectingUseCase @Inject constructor(
    private val repo: GuardianRepository,
) {
    suspend operator fun invoke(): Outcome<List<LinkedPerson>> = repo.protecting()
}

class RevokeLinkUseCase @Inject constructor(
    private val repo: GuardianRepository,
) {
    suspend operator fun invoke(linkId: Long): Outcome<Unit> = repo.revoke(linkId)
}

class ListAlertsUseCase @Inject constructor(
    private val repo: GuardianRepository,
) {
    suspend operator fun invoke(sinceEpoch: Long = 0): Outcome<List<GuardianAlert>> =
        repo.alerts(sinceEpoch)
}

class AckAlertUseCase @Inject constructor(
    private val repo: GuardianRepository,
) {
    suspend operator fun invoke(alertId: Long): Outcome<Unit> = repo.ack(alertId)
}
