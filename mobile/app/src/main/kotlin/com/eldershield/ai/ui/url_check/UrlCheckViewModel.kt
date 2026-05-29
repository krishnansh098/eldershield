package com.eldershield.ai.ui.url_check

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.usecase.CheckUrlUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UrlCheckViewModel @Inject constructor(
    private val checkUrl: CheckUrlUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(UrlCheckUiState())
    val state: StateFlow<UrlCheckUiState> = _state.asStateFlow()

    fun onInputChanged(text: String) {
        _state.update { it.copy(input = text, errorMessage = null) }
    }

    fun check() {
        val current = _state.value
        if (!current.canCheck) return
        _state.update { it.copy(isChecking = true, errorMessage = null, result = null) }
        viewModelScope.launch {
            when (val outcome = checkUrl(current.input)) {
                is Outcome.Success -> _state.update {
                    it.copy(isChecking = false, result = outcome.data)
                }
                is Outcome.Failure -> _state.update {
                    it.copy(isChecking = false, errorMessage = outcome.error.message)
                }
            }
        }
    }

    fun reset() {
        _state.update { UrlCheckUiState() }
    }
}
