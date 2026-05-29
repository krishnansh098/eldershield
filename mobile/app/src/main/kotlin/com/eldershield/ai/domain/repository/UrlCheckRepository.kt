package com.eldershield.ai.domain.repository

import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.UrlScanResult

interface UrlCheckRepository {
    suspend fun check(url: String): Outcome<UrlScanResult>
}
