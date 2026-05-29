package com.eldershield.ai.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DetectRequestDto(
    val text: String,
    @SerialName("user_id") val userId: String? = null,
    val sender: String? = null,
)

@Serializable
data class SenderVerdictDto(
    val type: String,
    val verdict: String,
    @SerialName("known_org") val knownOrg: String? = null,
    @SerialName("matched_against") val matchedAgainst: String? = null,
    val signals: List<String> = emptyList(),
)

@Serializable
data class DetectResponseDto(
    @SerialName("message_id") val messageId: Long,
    val classification: String,
    val confidence: Double,
    val text: String,
    val reasons: List<String> = emptyList(),
    @SerialName("safe_action") val safeAction: String = "",
    @SerialName("alerts_sent") val alertsSent: List<String> = emptyList(),
    @SerialName("sender_verdict") val senderVerdict: SenderVerdictDto? = null,
)
