package com.eldershield.ai.domain.model

import java.time.Instant

data class PairCode(
    val code: String,
    val expiresAt: Instant,
    val ttlSeconds: Int,
)

data class LinkedPerson(
    val linkId: Long,
    val userId: String,
    val phone: String?,
    val name: String?,
    val since: String,
)

data class GuardianAlert(
    val id: Long,
    val elderUserId: String,
    val elderPhone: String?,
    val messageId: Long?,
    val alertKind: String,        // "scam_message" | (future) "scam_url"
    val severity: String,         // "SUSPICIOUS" | "SCAM" | (future) "DANGEROUS"
    val summary: String,
    val createdAt: Instant,
    val ackedAt: Instant?,
) {
    val isAcked: Boolean get() = ackedAt != null
}
