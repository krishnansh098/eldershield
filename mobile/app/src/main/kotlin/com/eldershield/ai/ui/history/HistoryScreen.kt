package com.eldershield.ai.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eldershield.ai.domain.model.RiskLevel
import com.eldershield.ai.domain.model.ScanResult
import com.eldershield.ai.domain.model.ScanSource
import com.eldershield.ai.domain.repository.DetectionRepository
import com.eldershield.ai.ui.theme.DangerRed
import com.eldershield.ai.ui.theme.DangerRedLight
import com.eldershield.ai.ui.theme.SafeGreen
import com.eldershield.ai.ui.theme.SafeGreenLight
import com.eldershield.ai.ui.theme.WarmAmber
import com.eldershield.ai.ui.theme.WarmAmberLight
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

enum class HistoryFilter { ALL, SAFE, SUSPICIOUS, DANGEROUS }

data class HistoryUiState(
    val items: List<ScanResult> = emptyList(),
    val query: String = "",
    val filter: HistoryFilter = HistoryFilter.ALL,
    val isLoading: Boolean = true,
    val showClearConfirm: Boolean = false,
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repo: DetectionRepository,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(HistoryFilter.ALL)
    private val showClear = MutableStateFlow(false)

    val state: StateFlow<HistoryUiState> = combine(
        repo.history(limit = 200),
        queryFlow,
        filterFlow,
        showClear,
    ) { all, q, f, clear ->
        val filtered = all.asSequence()
            .filter { matchesFilter(it, f) }
            .filter { matchesQuery(it, q) }
            .toList()
        HistoryUiState(
            items = filtered,
            query = q,
            filter = f,
            isLoading = false,
            showClearConfirm = clear,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun onQueryChange(text: String) { queryFlow.update { text } }
    fun setFilter(f: HistoryFilter) { filterFlow.update { f } }
    fun showClearDialog() { showClear.update { true } }
    fun hideClearDialog() { showClear.update { false } }
    fun clearAll() {
        viewModelScope.launch {
            repo.clearHistory()
            showClear.update { false }
        }
    }

    private fun matchesFilter(s: ScanResult, f: HistoryFilter): Boolean = when (f) {
        HistoryFilter.ALL -> true
        HistoryFilter.SAFE -> s.risk == RiskLevel.SAFE
        HistoryFilter.SUSPICIOUS -> s.risk == RiskLevel.SUSPICIOUS
        HistoryFilter.DANGEROUS -> s.risk == RiskLevel.DANGEROUS
    }

    private fun matchesQuery(s: ScanResult, q: String): Boolean {
        if (q.isBlank()) return true
        val needle = q.trim().lowercase()
        return s.text.lowercase().contains(needle)
    }
}

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.showClearConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::hideClearDialog,
            title = { Text("Clear history?") },
            text = { Text("This removes every scan from your history on this phone. It cannot be undone.") },
            confirmButton = { TextButton(onClick = viewModel::clearAll) { Text("Clear all") } },
            dismissButton = { TextButton(onClick = viewModel::hideClearDialog) { Text("Cancel") } },
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("History") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.items.isNotEmpty() || state.query.isNotBlank() || state.filter != HistoryFilter.ALL) {
                        IconButton(onClick = viewModel::showClearDialog) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Clear history")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Search box
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search messages…") },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )

            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HistoryFilter.entries.forEach { f ->
                    FilterChip(
                        selected = state.filter == f,
                        onClick = { viewModel.setFilter(f) },
                        label = { Text(filterLabel(f)) },
                    )
                }
            }

            when {
                state.items.isEmpty() && (state.query.isBlank() && state.filter == HistoryFilter.ALL) ->
                    EmptyHistory(modifier = Modifier.fillMaxSize().padding(24.dp))
                state.items.isEmpty() ->
                    NoMatches(modifier = Modifier.fillMaxSize().padding(24.dp))
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.items, key = { it.id }) { scan -> ScanRow(scan) }
                }
            }
        }
    }
}

@Composable
private fun EmptyHistory(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.heightIn(min = 16.dp))
        Text("Nothing to look back on yet.", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.heightIn(min = 8.dp))
        Text(
            "Every message and link you check will appear here.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NoMatches(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("No matches.", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.heightIn(min = 8.dp))
        Text(
            "Try a different word or change the filter above.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val timestampFormat = DateTimeFormatter.ofPattern("MMM d, h:mm a").withZone(ZoneId.systemDefault())

@Composable
private fun ScanRow(scan: ScanResult) {
    val (label, icon, bg, fg) = riskVisualsFor(scan.risk)
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Risk dot
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(bg, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.heightIn(min = 12.dp))
            Column(Modifier.padding(start = 12.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.titleMedium, color = fg)
                    Text(
                        "  •  ${timestampFormat.format(scan.scannedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (scan.source == ScanSource.OFFLINE) {
                        Spacer(Modifier.heightIn(min = 4.dp))
                        AssistChip(
                            onClick = {},
                            enabled = false,
                            label = { Text("Offline", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = { Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            colors = AssistChipDefaults.assistChipColors(
                                disabledContainerColor = WarmAmberLight,
                                disabledLeadingIconContentColor = WarmAmber,
                                disabledLabelColor = WarmAmber,
                            ),
                            modifier = Modifier.padding(start = 8.dp).heightIn(min = 22.dp),
                        )
                    }
                }
                Spacer(Modifier.heightIn(min = 6.dp))
                Text(
                    text = scan.text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private data class RiskVisuals(val label: String, val icon: ImageVector, val bg: Color, val fg: Color)

@Composable
private fun riskVisualsFor(level: RiskLevel): RiskVisuals = when (level) {
    RiskLevel.SAFE       -> RiskVisuals("Safe", Icons.Outlined.CheckCircle, SafeGreenLight, SafeGreen)
    RiskLevel.SUSPICIOUS -> RiskVisuals("Be careful", Icons.Outlined.Warning, WarmAmberLight, WarmAmber)
    RiskLevel.DANGEROUS  -> RiskVisuals("Danger", Icons.Outlined.Error, DangerRedLight, DangerRed)
}

private fun filterLabel(f: HistoryFilter): String = when (f) {
    HistoryFilter.ALL -> "All"
    HistoryFilter.SAFE -> "Safe"
    HistoryFilter.SUSPICIOUS -> "Be careful"
    HistoryFilter.DANGEROUS -> "Danger"
}
