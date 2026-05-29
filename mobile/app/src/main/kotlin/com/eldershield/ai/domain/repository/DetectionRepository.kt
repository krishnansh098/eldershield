package com.eldershield.ai.domain.repository

import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.ScanResult
import kotlinx.coroutines.flow.Flow

interface DetectionRepository {
    suspend fun analyze(text: String, sender: String? = null): Outcome<ScanResult>
    fun history(limit: Int = 50): Flow<List<ScanResult>>
    suspend fun clearHistory(): Int
}
