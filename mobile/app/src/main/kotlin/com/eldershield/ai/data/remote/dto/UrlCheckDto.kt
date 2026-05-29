package com.eldershield.ai.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UrlCheckRequestDto(val url: String)

@Serializable
data class UrlCheckResponseDto(
    val url: String,
    val verdict: String,
    val reasons: List<String> = emptyList(),
    @SerialName("safe_action") val safeAction: String = "",
    @SerialName("matched_org") val matchedOrg: String? = null,
    @SerialName("threat_types") val threatTypes: List<String> = emptyList(),
)
