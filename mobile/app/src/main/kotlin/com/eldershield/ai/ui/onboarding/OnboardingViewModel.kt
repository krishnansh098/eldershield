package com.eldershield.ai.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.usecase.RequestOtpUseCase
import com.eldershield.ai.domain.usecase.VerifyOtpUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val requestOtp: RequestOtpUseCase,
    private val verifyOtp: VerifyOtpUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    fun onPhoneChanged(text: String) {
        _state.update { it.copy(phone = text, errorMessage = null) }
    }

    fun onOtpChanged(text: String) {
        _state.update { it.copy(otp = text.filter { c -> c.isDigit() }.take(6), errorMessage = null) }
    }

    fun submitPhone() {
        val current = _state.value
        if (!current.canSubmitPhone) return
        _state.update { it.copy(isRequestingOtp = true, errorMessage = null) }
        viewModelScope.launch {
            when (val outcome = requestOtp(current.phone)) {
                is Outcome.Success -> {
                    _state.update {
                        it.copy(
                            isRequestingOtp = false,
                            phoneSubmitted = true,
                            resendCooldownSeconds = outcome.data.cooldownSeconds,
                        )
                    }
                    startCooldownTicker()
                }
                is Outcome.Failure -> _state.update {
                    it.copy(isRequestingOtp = false, errorMessage = outcome.error.message)
                }
            }
        }
    }

    fun verify() {
        val current = _state.value
        if (!current.canVerify) return
        _state.update { it.copy(isVerifying = true, errorMessage = null) }
        viewModelScope.launch {
            when (val outcome = verifyOtp(current.phone, current.otp)) {
                is Outcome.Success -> _state.update {
                    it.copy(isVerifying = false, signedIn = true)
                }
                is Outcome.Failure -> _state.update {
                    it.copy(isVerifying = false, errorMessage = outcome.error.message)
                }
            }
        }
    }

    fun resendOtp() {
        if (_state.value.resendCooldownSeconds > 0) return
        submitPhone()
    }

    fun editPhone() {
        _state.update { it.copy(phoneSubmitted = false, otp = "", errorMessage = null) }
    }

    private fun startCooldownTicker() {
        viewModelScope.launch {
            while (_state.value.resendCooldownSeconds > 0) {
                delay(1000)
                _state.update { it.copy(resendCooldownSeconds = (it.resendCooldownSeconds - 1).coerceAtLeast(0)) }
            }
        }
    }
}
