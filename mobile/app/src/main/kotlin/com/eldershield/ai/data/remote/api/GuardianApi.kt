package com.eldershield.ai.data.remote.api

import com.eldershield.ai.data.remote.dto.AlertsResponseDto
import com.eldershield.ai.data.remote.dto.LinkedListResponseDto
import com.eldershield.ai.data.remote.dto.PairCodeResponseDto
import com.eldershield.ai.data.remote.dto.RedeemRequestDto
import com.eldershield.ai.data.remote.dto.RedeemResponseDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface GuardianApi {
    @POST("api/v1/guardian/pair-code")
    suspend fun generatePairCode(): PairCodeResponseDto

    @POST("api/v1/guardian/redeem")
    suspend fun redeem(@Body request: RedeemRequestDto): RedeemResponseDto

    @GET("api/v1/guardian/my-guardians")
    suspend fun myGuardians(): LinkedListResponseDto

    @GET("api/v1/guardian/protecting")
    suspend fun protecting(): LinkedListResponseDto

    @DELETE("api/v1/guardian/links/{link_id}")
    suspend fun revoke(@Path("link_id") linkId: Long)

    @GET("api/v1/guardian/alerts")
    suspend fun alerts(@Query("since_epoch") sinceEpoch: Long = 0): AlertsResponseDto

    @POST("api/v1/guardian/alerts/{alert_id}/ack")
    suspend fun ack(@Path("alert_id") alertId: Long)
}
