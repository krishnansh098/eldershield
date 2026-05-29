package com.eldershield.ai.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "eldershield_prefs")

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val context: Context,
) {
    private object Keys {
        val DEVICE_USER_ID = stringPreferencesKey("device_user_id")
        val ELDER_MODE = booleanPreferencesKey("elder_mode")
        val SEEN_ONBOARDING = booleanPreferencesKey("seen_onboarding")
    }

    /** Stable pseudo-user-id for pre-auth detect calls. Replaced by JWT subject after sign-in. */
    val deviceUserId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEVICE_USER_ID] ?: UUID.randomUUID().toString().also { newId ->
            context.dataStore.edit { it[Keys.DEVICE_USER_ID] = newId }
        }
    }

    val elderMode: Flow<Boolean> = context.dataStore.data.map { it[Keys.ELDER_MODE] ?: true }

    suspend fun setElderMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ELDER_MODE] = enabled }
    }

    /** False on first launch → show the onboarding pager once. */
    val seenOnboarding: Flow<Boolean> = context.dataStore.data.map { it[Keys.SEEN_ONBOARDING] ?: false }

    suspend fun markOnboardingSeen() {
        context.dataStore.edit { it[Keys.SEEN_ONBOARDING] = true }
    }
}
