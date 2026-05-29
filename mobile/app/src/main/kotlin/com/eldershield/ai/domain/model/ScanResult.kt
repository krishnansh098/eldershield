package com.eldershield.ai.domain.model

import java.time.Instant

/**
 * Sender-verification outcome from the backend.
 *
 * `verdict` mirrors the server-side string:
 *   verified | unknown | lookalike | freemail_impersonator | untrusted_mobile | none
 */
data class SenderVerdict(
    val type: String,
    val verdict: String,
    val knownOrg: String?,
    val matchedAgainst: String?,
    val signals: List<String>,
) {
    val isVerified: Boolean get() = verdict == "verified"
    val isImpersonating: Boolean
        get() = verdict in setOf("lookalike", "freemail_impersonator")
    val isMobileClaimingBank: Boolean get() = verdict == "untrusted_mobile"
}

enum class ScanSource { ONLINE, OFFLINE }

data class ScanResult(
    val id: Long,
    val text: String,
    val risk: RiskLevel,
    val confidence: Double,
    val reasons: List<String>,
    val safeAction: String,
    val scannedAt: Instant,
    val senderVerdict: SenderVerdict? = null,
    val source: ScanSource = ScanSource.ONLINE,
)
