package com.eldershield.ai.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PairCodeResponseDto(
    val code: String,
    @SerialName("expires_at_epoch") val expiresAtEpoch: Long,
    @SerialName("ttl_seconds") val ttlSeconds: Int,
)

@Serializable
data class RedeemRequestDto(val code: String)

@Serializable
data class RedeemResponseDto(
    val ok: Boolean,
    @SerialName("elder_user_id") val elderUserId: String? = null,
    @SerialName("elder_phone") val elderPhone: String? = null,
)

@Serializable
data class LinkedPersonDto(
    @SerialName("link_id") val linkId: Long,
    @SerialName("user_id") val userId: String,
    val phone: String? = null,
    val name: String? = null,
    val since: String,
)

@Serializable
data class LinkedListResponseDto(val items: List<LinkedPersonDto> = emptyList())

@Serializable
data class GuardianAlertDto(
    val id: Long,
    @SerialName("elder_user_id") val elderUserId: String,
    @SerialName("elder_phone") val elderPhone: String? = null,
    @SerialName("message_id") val messageId: Long? = null,
    @SerialName("alert_kind") val alertKind: String,
    val severity: String,
    val summary: String,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("acked_at") val ackedAt: Long? = null,
)

@Serializable
data class AlertsResponseDto(val items: List<GuardianAlertDto> = emptyList())
