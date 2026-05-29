package com.eldershield.ai.data.repository

import com.eldershield.ai.core.AppError
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.core.network.safeApiCall
import com.eldershield.ai.data.remote.api.GuardianApi
import com.eldershield.ai.data.remote.dto.GuardianAlertDto
import com.eldershield.ai.data.remote.dto.LinkedPersonDto
import com.eldershield.ai.data.remote.dto.RedeemRequestDto
import com.eldershield.ai.domain.model.GuardianAlert
import com.eldershield.ai.domain.model.LinkedPerson
import com.eldershield.ai.domain.model.PairCode
import com.eldershield.ai.domain.repository.GuardianRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GuardianRepositoryImpl @Inject constructor(
    private val api: GuardianApi,
) : GuardianRepository {

    override suspend fun generatePairCode(): Outcome<PairCode> =
        when (val r = safeApiCall { api.generatePairCode() }) {
            is Outcome.Success -> Outcome.Success(
                PairCode(
                    code = r.data.code,
                    expiresAt = Instant.ofEpochSecond(r.data.expiresAtEpoch),
                    ttlSeconds = r.data.ttlSeconds,
                )
            )
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun redeem(code: String): Outcome<String?> =
        when (val r = safeApiCall { api.redeem(RedeemRequestDto(code)) }) {
            is Outcome.Success -> Outcome.Success(r.data.elderPhone)
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun myGuardians(): Outcome<List<LinkedPerson>> =
        when (val r = safeApiCall { api.myGuardians() }) {
            is Outcome.Success -> Outcome.Success(r.data.items.map { it.toDomain() })
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun protecting(): Outcome<List<LinkedPerson>> =
        when (val r = safeApiCall { api.protecting() }) {
            is Outcome.Success -> Outcome.Success(r.data.items.map { it.toDomain() })
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun revoke(linkId: Long): Outcome<Unit> =
        when (val r = safeApiCall { api.revoke(linkId) }) {
            is Outcome.Success -> Outcome.Success(Unit)
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun alerts(sinceEpoch: Long): Outcome<List<GuardianAlert>> =
        when (val r = safeApiCall { api.alerts(sinceEpoch) }) {
            is Outcome.Success -> Outcome.Success(r.data.items.map { it.toDomain() })
            is Outcome.Failure -> r.toUserFacing()
        }

    override suspend fun ack(alertId: Long): Outcome<Unit> =
        when (val r = safeApiCall { api.ack(alertId) }) {
            is Outcome.Success -> Outcome.Success(Unit)
            is Outcome.Failure -> r.toUserFacing()
        }

    private fun LinkedPersonDto.toDomain() = LinkedPerson(
        linkId = linkId, userId = userId, phone = phone, name = name, since = since,
    )

    private fun GuardianAlertDto.toDomain() = GuardianAlert(
        id = id,
        elderUserId = elderUserId,
        elderPhone = elderPhone,
        messageId = messageId,
        alertKind = alertKind,
        severity = severity,
        summary = summary,
        createdAt = Instant.ofEpochSecond(createdAt),
        ackedAt = ackedAt?.let(Instant::ofEpochSecond),
    )
}

/** Map server 4xx detail strings to elder-friendly copy. */
private fun Outcome.Failure.toUserFacing(): Outcome.Failure = when (val e = error) {
    is AppError.Server -> when (e.code) {
        400 -> Outcome.Failure(AppError.Unknown("That code didn't work. Check it and try again."))
        401, 403 -> Outcome.Failure(AppError.Unknown("Please sign in again."))
        404 -> Outcome.Failure(AppError.Unknown("That doesn't exist or has already been removed."))
        429 -> Outcome.Failure(AppError.Unknown("Please wait a moment before trying again."))
        in 500..599 -> Outcome.Failure(AppError.Unknown("Something went wrong on our side. Please try again."))
        else -> this
    }
    else -> this
}
