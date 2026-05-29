package com.eldershield.ai.data.repository

import com.eldershield.ai.core.AppError
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.core.network.safeApiCall
import com.eldershield.ai.data.local.dao.ScanDao
import com.eldershield.ai.data.local.entity.ScanEntity
import com.eldershield.ai.data.local.preferences.UserPreferencesRepository
import com.eldershield.ai.data.ml.OnDeviceClassifier
import com.eldershield.ai.data.remote.api.DetectionApi
import com.eldershield.ai.data.remote.dto.DetectRequestDto
import com.eldershield.ai.data.remote.dto.DetectResponseDto
import com.eldershield.ai.data.remote.dto.SenderVerdictDto
import com.eldershield.ai.domain.model.RiskLevel
import com.eldershield.ai.domain.model.ScanResult
import com.eldershield.ai.domain.model.ScanSource
import com.eldershield.ai.domain.model.SenderVerdict
import com.eldershield.ai.domain.repository.DetectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DetectionRepositoryImpl @Inject constructor(
    private val api: DetectionApi,
    private val dao: ScanDao,
    private val prefs: UserPreferencesRepository,
    private val onDevice: OnDeviceClassifier,
    private val json: Json,
) : DetectionRepository {

    private val reasonsSerializer = ListSerializer(String.serializer())

    override suspend fun analyze(text: String, sender: String?): Outcome<ScanResult> {
        val userId = prefs.deviceUserId.first()
        val request = DetectRequestDto(text = text, userId = userId, sender = sender)
        val onlineOutcome = safeApiCall { api.detect(request) }
        return when (onlineOutcome) {
            is Outcome.Success -> {
                val scan = onlineOutcome.data.toScanResult()
                dao.insert(scan.toEntity(json, reasonsSerializer))
                Outcome.Success(scan)
            }
            is Outcome.Failure -> {
                // Network is down (Offline/Timeout) — fall back to the on-device model.
                if (onlineOutcome.error is AppError.Offline || onlineOutcome.error is AppError.Timeout) {
                    val offline = runOfflineFallback(text)
                    if (offline != null) {
                        Timber.i("Online detect failed (%s); used on-device fallback", onlineOutcome.error)
                        dao.insert(offline.toEntity(json, reasonsSerializer))
                        return Outcome.Success(offline)
                    }
                }
                onlineOutcome
            }
        }
    }

    private suspend fun runOfflineFallback(text: String): ScanResult? {
        val verdict = onDevice.classify(text) ?: return null
        val risk = RiskLevel.fromBackendClassification(verdict.label, verdict.confidence)
        return ScanResult(
            id = -System.currentTimeMillis(),   // negative id distinguishes offline scans from server ones
            text = text,
            risk = risk,
            confidence = verdict.confidence,
            reasons = listOf(
                "You appear to be offline. We checked this message on your device only.",
                offlineReasonFor(risk),
            ),
            safeAction = offlineActionFor(risk),
            scannedAt = Instant.now(),
            senderVerdict = null,
            source = ScanSource.OFFLINE,
        )
    }

    private fun offlineReasonFor(risk: RiskLevel): String = when (risk) {
        RiskLevel.SAFE       -> "This message looks normal."
        RiskLevel.SUSPICIOUS -> "Some parts of this message look unusual."
        RiskLevel.DANGEROUS  -> "This message has features common to scams."
    }

    private fun offlineActionFor(risk: RiskLevel): String = when (risk) {
        RiskLevel.SAFE       -> "Connect to the internet for a deeper check if you're still unsure."
        RiskLevel.SUSPICIOUS -> "Don't click any links yet. Re-check when you're back online for a deeper review."
        RiskLevel.DANGEROUS  -> "Do not click anything or share any code. Delete this message."
    }

    override fun history(limit: Int): Flow<List<ScanResult>> =
        dao.observeRecent(limit).map { rows -> rows.map { it.toScanResult(json, reasonsSerializer) } }

    override suspend fun clearHistory(): Int = dao.clear()

    private fun DetectResponseDto.toScanResult(): ScanResult = ScanResult(
        id = messageId,
        text = text,
        risk = RiskLevel.fromBackendClassification(classification, confidence),
        confidence = confidence,
        reasons = reasons,
        safeAction = safeAction,
        scannedAt = Instant.now(),
        senderVerdict = senderVerdict?.toDomain(),
        source = ScanSource.ONLINE,
    )

    private fun SenderVerdictDto.toDomain() = SenderVerdict(
        type = type,
        verdict = verdict,
        knownOrg = knownOrg,
        matchedAgainst = matchedAgainst,
        signals = signals,
    )

    private fun ScanResult.toEntity(
        json: Json,
        ser: kotlinx.serialization.KSerializer<List<String>>,
    ) = ScanEntity(
        id = 0,
        text = text,
        classification = risk.name,
        confidence = confidence,
        reasonsJson = json.encodeToString(ser, reasons),
        safeAction = safeAction,
        scannedAtEpochMs = scannedAt.toEpochMilli(),
    )

    private fun ScanEntity.toScanResult(
        json: Json,
        ser: kotlinx.serialization.KSerializer<List<String>>,
    ) = ScanResult(
        id = id,
        text = text,
        risk = runCatching { RiskLevel.valueOf(classification) }.getOrDefault(RiskLevel.SUSPICIOUS),
        confidence = confidence,
        reasons = runCatching { json.decodeFromString(ser, reasonsJson) }.getOrDefault(emptyList()),
        safeAction = safeAction,
        scannedAt = Instant.ofEpochMilli(scannedAtEpochMs),
        senderVerdict = null,
        source = ScanSource.ONLINE,
    )
}
