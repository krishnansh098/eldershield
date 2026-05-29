package com.eldershield.ai.domain.model

data class User(
    val userId: String,
    val phone: String?,
    val email: String?,
    val name: String?,
) {
    /** What to show on a "signed in as" line — email preferred, then phone, then id fallback. */
    val displayHandle: String
        get() = email ?: phone ?: userId
}
