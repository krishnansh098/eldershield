package com.eldershield.ai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eldershield.ai.data.local.preferences.Session
import com.eldershield.ai.data.local.preferences.SessionRepository
import com.eldershield.ai.data.local.preferences.UserPreferencesRepository
import com.eldershield.ai.domain.usecase.SignOutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val handle: String? = null,   // email-or-phone of the signed-in user
    val name: String? = null,
    val elderMode: Boolean = true,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val sessionRepo: SessionRepository,
    private val prefs: UserPreferencesRepository,
    private val signOut: SignOutUseCase,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = combine(
        sessionRepo.session,
        prefs.elderMode,
    ) { session, elder ->
        val signedIn = session as? Session.SignedIn
        SettingsUiState(
            handle = signedIn?.handle,
            name = signedIn?.name,
            elderMode = elder,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState())

    fun toggleElderMode() {
        viewModelScope.launch {
            prefs.setElderMode(!state.value.elderMode)
        }
    }

    fun signOut() = signOut.invoke()
}
