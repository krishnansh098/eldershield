package com.eldershield.ai.data.remote.api

import com.eldershield.ai.data.remote.dto.UrlCheckRequestDto
import com.eldershield.ai.data.remote.dto.UrlCheckResponseDto
import retrofit2.http.Body
import retrofit2.http.POST

interface UrlCheckApi {
    @POST("api/v1/check-url")
    suspend fun check(@Body request: UrlCheckRequestDto): UrlCheckResponseDto
}
