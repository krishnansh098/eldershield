package com.eldershield.ai.data.repository

import com.eldershield.ai.core.Outcome
import com.eldershield.ai.core.network.safeApiCall
import com.eldershield.ai.data.remote.api.UrlCheckApi
import com.eldershield.ai.data.remote.dto.UrlCheckRequestDto
import com.eldershield.ai.domain.model.UrlRiskLevel
import com.eldershield.ai.domain.model.UrlScanResult
import com.eldershield.ai.domain.repository.UrlCheckRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UrlCheckRepositoryImpl @Inject constructor(
    private val api: UrlCheckApi,
) : UrlCheckRepository {
    override suspend fun check(url: String): Outcome<UrlScanResult> {
        return when (val outcome = safeApiCall { api.check(UrlCheckRequestDto(url)) }) {
            is Outcome.Success -> {
                val dto = outcome.data
                Outcome.Success(
                    UrlScanResult(
                        url = dto.url,
                        risk = UrlRiskLevel.fromVerdict(dto.verdict),
                        reasons = dto.reasons,
                        safeAction = dto.safeAction,
                        matchedOrg = dto.matchedOrg,
                        threatTypes = dto.threatTypes,
                    )
                )
            }
            is Outcome.Failure -> outcome
        }
    }
}
