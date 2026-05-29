package com.eldershield.ai.domain.model

enum class UrlRiskLevel {
    SAFE,
    SUSPICIOUS,
    DANGEROUS,
    UNKNOWN;

    companion object {
        fun fromVerdict(verdict: String): UrlRiskLevel = when (verdict.lowercase()) {
            "safe" -> SAFE
            "suspicious" -> SUSPICIOUS
            "dangerous" -> DANGEROUS
            else -> UNKNOWN
        }
    }
}

data class UrlScanResult(
    val url: String,
    val risk: UrlRiskLevel,
    val reasons: List<String>,
    val safeAction: String,
    val matchedOrg: String?,
    val threatTypes: List<String>,
)
