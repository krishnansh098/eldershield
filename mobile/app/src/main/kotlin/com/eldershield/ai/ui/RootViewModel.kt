package com.eldershield.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eldershield.ai.data.local.preferences.Session
import com.eldershield.ai.data.local.preferences.SessionRepository
import com.eldershield.ai.data.local.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Root-level viewmodel.
 *
 * Exposes:
 *  - `session`: current Session (drives auth gating)
 *  - `elderMode`: typography-scale toggle (drives the theme)
 *  - `seenOnboarding`: gates the first-run pager (the splash routes off this)
 */
@HiltViewModel
class RootViewModel @Inject constructor(
    sessionRepo: SessionRepository,
    private val prefs: UserPreferencesRepository,
) : ViewModel() {
    val session: StateFlow<Session> = sessionRepo.session
    val isSignedIn: Boolean get() = session.value is Session.SignedIn

    val elderMode: StateFlow<Boolean> = prefs.elderMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val seenOnboarding: StateFlow<Boolean> = prefs.seenOnboarding
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun markOnboardingSeen() {
        viewModelScope.launch { prefs.markOnboardingSeen() }
    }
}
