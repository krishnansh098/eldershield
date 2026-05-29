package com.eldershield.ai.domain.repository

import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.GuardianAlert
import com.eldershield.ai.domain.model.LinkedPerson
import com.eldershield.ai.domain.model.PairCode

interface GuardianRepository {
    suspend fun generatePairCode(): Outcome<PairCode>
    suspend fun redeem(code: String): Outcome<String?>           // returns elder phone if OK
    suspend fun myGuardians(): Outcome<List<LinkedPerson>>
    suspend fun protecting(): Outcome<List<LinkedPerson>>
    suspend fun revoke(linkId: Long): Outcome<Unit>
    suspend fun alerts(sinceEpoch: Long = 0): Outcome<List<GuardianAlert>>
    suspend fun ack(alertId: Long): Outcome<Unit>
}
