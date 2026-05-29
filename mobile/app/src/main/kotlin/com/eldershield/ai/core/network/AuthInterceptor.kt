package com.eldershield.ai.core.network

import com.eldershield.ai.data.local.preferences.SessionRepository
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Injects `Authorization: Bearer <token>` on every request when a session exists.
 * On a 401 from the server, clears the session — the nav graph observes
 * SessionRepository and routes back to Welcome automatically.
 *
 * Note: /auth/request-otp and /auth/verify-otp are pre-login, so they normally
 * have no token to attach — the interceptor short-circuits gracefully.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val session: SessionRepository,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = session.currentToken()
        val request = if (token.isNullOrBlank()) {
            original
        } else {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        val response = chain.proceed(request)
        if (response.code == 401) {
            // Token is gone or expired server-side. Clear locally so UI returns to Welcome.
            session.clear()
        }
        return response
    }
}
