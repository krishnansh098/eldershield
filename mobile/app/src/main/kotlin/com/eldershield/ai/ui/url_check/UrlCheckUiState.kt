package com.eldershield.ai.ui.url_check

import com.eldershield.ai.domain.model.UrlScanResult

data class UrlCheckUiState(
    val input: String = "",
    val isChecking: Boolean = false,
    val result: UrlScanResult? = null,
    val errorMessage: String? = null,
) {
    val canCheck: Boolean get() = input.trim().length >= 3 && !isChecking
}
