package com.eldershield.ai.data.local.preferences

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the JWT + user profile in EncryptedSharedPreferences (Keystore-backed).
 *
 * Both auth paths — phone-OTP and email/password — write the same Session.SignedIn
 * record. Either `phone` OR `email` is populated; the other is null. UI shows the
 * non-null one as the user's account handle.
 */
@Singleton
class SessionRepository @Inject constructor(context: Context) {

    private val prefs = run {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "eldershield_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private val _session = MutableStateFlow(loadFromDisk())
    val session: StateFlow<Session> = _session.asStateFlow()

    fun saveSession(token: String, userId: String, phone: String?, email: String?, name: String?) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_PHONE, phone)
            .putString(KEY_EMAIL, email)
            .putString(KEY_NAME, name)
            .apply()
        _session.value = Session.SignedIn(token, userId, phone, email, name)
    }

    /** Update the cached display name without changing the token or identifiers. */
    fun updateProfileCache(name: String?) {
        val current = _session.value as? Session.SignedIn ?: return
        prefs.edit().putString(KEY_NAME, name).apply()
        _session.value = current.copy(name = name)
    }

    fun clear() {
        prefs.edit().clear().apply()
        _session.value = Session.SignedOut
    }

    /** Synchronous read for OkHttp interceptor — fast, in-memory after first read. */
    fun currentToken(): String? = (_session.value as? Session.SignedIn)?.token

    private fun loadFromDisk(): Session {
        val token = prefs.getString(KEY_TOKEN, null) ?: return Session.SignedOut
        val userId = prefs.getString(KEY_USER_ID, null) ?: return Session.SignedOut
        val phone = prefs.getString(KEY_PHONE, null)
        val email = prefs.getString(KEY_EMAIL, null)
        // Need at least one identifier to consider the session valid.
        if (phone.isNullOrBlank() && email.isNullOrBlank()) return Session.SignedOut
        val name = prefs.getString(KEY_NAME, null)
        return Session.SignedIn(token, userId, phone, email, name)
    }

    private companion object {
        const val KEY_TOKEN = "access_token"
        const val KEY_USER_ID = "user_id"
        const val KEY_PHONE = "phone"
        const val KEY_EMAIL = "email"
        const val KEY_NAME = "name"
    }
}

sealed interface Session {
    data object SignedOut : Session
    data class SignedIn(
        val token: String,
        val userId: String,
        val phone: String?,
        val email: String?,
        val name: String?,
    ) : Session {
        /** Email preferred, then phone, for display. */
        val handle: String? get() = email ?: phone
    }
}
