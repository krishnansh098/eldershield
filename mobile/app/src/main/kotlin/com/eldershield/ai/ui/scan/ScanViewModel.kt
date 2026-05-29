package com.eldershield.ai.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.usecase.AnalyzeMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val analyzeMessage: AnalyzeMessageUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    fun onSenderChanged(text: String) {
        _state.update { it.copy(sender = text, errorMessage = null) }
    }

    fun onInputChanged(text: String) {
        _state.update { it.copy(input = text, errorMessage = null) }
    }

    fun analyze() {
        val current = _state.value
        if (!current.canAnalyze) return
        _state.update { it.copy(isAnalyzing = true, errorMessage = null, result = null) }
        viewModelScope.launch {
            when (val outcome = analyzeMessage(current.input, current.sender)) {
                is Outcome.Success -> _state.update {
                    it.copy(isAnalyzing = false, result = outcome.data)
                }
                is Outcome.Failure -> _state.update {
                    it.copy(isAnalyzing = false, errorMessage = outcome.error.message)
                }
            }
        }
    }

    fun dismissResult() {
        _state.update { ScanUiState() }
    }
}
