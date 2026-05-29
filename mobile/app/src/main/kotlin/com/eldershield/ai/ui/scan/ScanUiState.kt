package com.eldershield.ai.ui.scan

import com.eldershield.ai.domain.model.ScanResult

data class ScanUiState(
    val sender: String = "",
    val input: String = "",
    val isAnalyzing: Boolean = false,
    val result: ScanResult? = null,
    val errorMessage: String? = null,
) {
    val canAnalyze: Boolean get() = input.trim().length >= 3 && !isAnalyzing
}
