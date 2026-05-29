package com.eldershield.ai.data.remote.api

import com.eldershield.ai.data.remote.dto.DetectRequestDto
import com.eldershield.ai.data.remote.dto.DetectResponseDto
import retrofit2.http.Body
import retrofit2.http.POST

interface DetectionApi {
    @POST("api/v1/detect")
    suspend fun detect(@Body request: DetectRequestDto): DetectResponseDto
}
