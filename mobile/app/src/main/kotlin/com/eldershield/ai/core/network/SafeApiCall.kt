package com.eldershield.ai.core.network

import com.eldershield.ai.core.AppError
import com.eldershield.ai.core.Outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import timber.log.Timber
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

suspend inline fun <T> safeApiCall(crossinline block: suspend () -> T): Outcome<T> =
    withContext(Dispatchers.IO) {
        try {
            Outcome.Success(block())
        } catch (e: UnknownHostException) {
            Timber.w(e, "Offline")
            Outcome.Failure(AppError.Offline)
        } catch (e: SocketTimeoutException) {
            Timber.w(e, "Timeout")
            Outcome.Failure(AppError.Timeout)
        } catch (e: HttpException) {
            Timber.w(e, "HTTP ${e.code()}")
            Outcome.Failure(AppError.Server(e.code(), e.message()))
        } catch (e: IOException) {
            Timber.w(e, "IO")
            Outcome.Failure(AppError.Unknown(e.message ?: "Network error"))
        } catch (e: Exception) {
            Timber.e(e, "Unexpected")
            Outcome.Failure(AppError.Unknown(e.message ?: "Unknown error"))
        }
    }
