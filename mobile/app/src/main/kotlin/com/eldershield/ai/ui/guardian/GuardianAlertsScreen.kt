package com.eldershield.ai.ui.guardian

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eldershield.ai.core.Outcome
import com.eldershield.ai.domain.model.GuardianAlert
import com.eldershield.ai.domain.usecase.AckAlertUseCase
import com.eldershield.ai.domain.usecase.ListAlertsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class GuardianAlertsUiState(
    val isLoading: Boolean = false,
    val items: List<GuardianAlert> = emptyList(),
    val errorMessage: String? = null,
)

@HiltViewModel
class GuardianAlertsViewModel @Inject constructor(
    private val list: ListAlertsUseCase,
    private val ack: AckAlertUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(GuardianAlertsUiState())
    val state: StateFlow<GuardianAlertsUiState> = _state.asStateFlow()

    init {
        refresh()
        startPolling()
    }

    fun refresh() {
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val r = list()) {
                is Outcome.Success -> _state.update {
                    it.copy(isLoading = false, items = r.data)
                }
                is Outcome.Failure -> _state.update {
                    it.copy(isLoading = false, errorMessage = r.error.message)
                }
            }
        }
    }

    fun acknowledge(alertId: Long) {
        viewModelScope.launch {
            ack(alertId)
            refresh()
        }
    }

    private fun startPolling() {
        viewModelScope.launch {
            while (true) {
                delay(15_000)
                when (val r = list()) {
                    is Outcome.Success -> _state.update { it.copy(items = r.data) }
                    is Outcome.Failure -> { /* keep showing last good state */ }
                }
            }
        }
    }
}

@Composable
fun GuardianAlertsScreen(
    onBack: () -> Unit,
    viewModel: GuardianAlertsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Alerts") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.isLoading && state.items.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) { CircularProgressIndicator() }
            }
            state.items.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.heightIn(min = 48.dp, max = 48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "All quiet.",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "You'll be notified here when ElderShield detects a dangerous scam aimed at someone you're protecting.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.items, key = { it.id }) { alert ->
                        AlertCard(alert = alert, onAck = { viewModel.acknowledge(alert.id) })
                    }
                }
            }
        }
    }
}

private val timestampFormat = DateTimeFormatter.ofPattern("MMM d, h:mm a").withZone(ZoneId.systemDefault())

@Composable
private fun AlertCard(alert: GuardianAlert, onAck: () -> Unit) {
    val container = when {
        alert.isAcked -> MaterialTheme.colorScheme.surface
        alert.severity == "SCAM" -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = alert.elderPhone ?: "Linked elder",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "  •  ${timestampFormat.format(alert.createdAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = alert.summary,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (!alert.isAcked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onAck) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                        Text("  Got it", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                alert.ackedAt?.let {
                    Text(
                        text = "Acknowledged ${timestampFormat.format(it)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
