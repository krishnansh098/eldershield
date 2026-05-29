package com.eldershield.ai.domain.model

/**
 * The three plain-language risk bands shown to the user.
 *
 * Mapping from backend classification (existing API):
 *   SAFE       -> SAFE
 *   SUSPICIOUS -> SUSPICIOUS   (added once backend ML returns it; currently confidence-banded)
 *   SCAM       -> DANGEROUS
 */
enum class RiskLevel {
    SAFE,
    SUSPICIOUS,
    DANGEROUS;

    companion object {
        fun fromBackendClassification(classification: String, confidence: Double): RiskLevel {
            return when (classification.uppercase()) {
                "SAFE"       -> if (confidence < 0.85) SUSPICIOUS else SAFE
                "SUSPICIOUS" -> SUSPICIOUS
                "SCAM"       -> if (confidence < 0.75) SUSPICIOUS else DANGEROUS
                else         -> SUSPICIOUS // fail closed
            }
        }
    }
}
