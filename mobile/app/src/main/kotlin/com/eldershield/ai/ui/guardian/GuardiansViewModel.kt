package com.eldershield.ai.ui.guardian

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.LinkedPerson
import com.eldershield.ai.domain.usecase.ListMyGuardiansUseCase
import com.eldershield.ai.domain.usecase.ListProtectingUseCase
import com.eldershield.ai.domain.usecase.RevokeLinkUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GuardiansUiState(
    val isLoading: Boolean = false,
    val myGuardians: List<LinkedPerson> = emptyList(),
    val protecting: List<LinkedPerson> = emptyList(),
    val errorMessage: String? = null,
    val pendingRevoke: LinkedPerson? = null,
)

@HiltViewModel
class GuardiansViewModel @Inject constructor(
    private val listMy: ListMyGuardiansUseCase,
    private val listProtecting: ListProtectingUseCase,
    private val revoke: RevokeLinkUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(GuardiansUiState())
    val state: StateFlow<GuardiansUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val (my, prot) = awaitAll(
                async { listMy() },
                async { listProtecting() },
            )
            val (myList, myErr) = unpack(my)
            val (protList, protErr) = unpack(prot)
            _state.update {
                it.copy(
                    isLoading = false,
                    myGuardians = myList,
                    protecting = protList,
                    errorMessage = myErr ?: protErr,
                )
            }
        }
    }

    fun requestRevoke(person: LinkedPerson) {
        _state.update { it.copy(pendingRevoke = person) }
    }

    fun cancelRevoke() {
        _state.update { it.copy(pendingRevoke = null) }
    }

    fun confirmRevoke() {
        val target = _state.value.pendingRevoke ?: return
        viewModelScope.launch {
            when (val r = revoke(target.linkId)) {
                is Outcome.Success -> {
                    _state.update { it.copy(pendingRevoke = null) }
                    refresh()
                }
                is Outcome.Failure -> _state.update {
                    it.copy(pendingRevoke = null, errorMessage = r.error.message)
                }
            }
        }
    }

    private fun unpack(outcome: Outcome<List<LinkedPerson>>): Pair<List<LinkedPerson>, String?> =
        when (outcome) {
            is Outcome.Success -> outcome.data to null
            is Outcome.Failure -> emptyList<LinkedPerson>() to outcome.error.message
        }
}
