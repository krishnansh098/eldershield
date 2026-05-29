package com.eldershield.ai.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eldershield.ai.R
import com.eldershield.ai.domain.model.RiskLevel
import com.eldershield.ai.domain.model.ScanResult
import com.eldershield.ai.domain.repository.DetectionRepository
import com.eldershield.ai.domain.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class HomeUiState(
    val recentScans: List<ScanResult> = emptyList(),
    val unreadNotifications: Int = 0,
    val scansThisWeek: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    detection: DetectionRepository,
    notifications: NotificationRepository,
) : ViewModel() {
    val state: StateFlow<HomeUiState> = combine(
        detection.history(limit = 50),
        notifications.observeUnreadCount(),
    ) { scans, unread ->
        val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        HomeUiState(
            recentScans = scans.take(3),
            unreadNotifications = unread,
            scansThisWeek = scans.count { it.scannedAt.toEpochMilli() > weekAgo },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}

@Composable
fun HomeScreen(
    onCheckMessage: () -> Unit,
    onCheckLink: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                ShieldHero(
                    onOpenSettings = onOpenSettings,
                    onOpenNotifications = onOpenNotifications,
                    unreadCount = state.unreadNotifications,
                )
            }
            item { ProtectionStatusCard(weekCount = state.scansThisWeek) }
            item {
                PrimaryActions(
                    onCheckMessage = onCheckMessage,
                    onCheckLink = onCheckLink,
                )
            }
            item {
                RecentActivityCard(
                    recent = state.recentScans,
                    onOpenAll = onOpenHistory,
                )
            }
        }
    }
}

@Composable
private fun ShieldHero(
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    unreadCount: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.heightIn(min = 12.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BadgedBox(badge = {
                if (unreadCount > 0) {
                    Badge { Text(unreadCount.toString()) }
                }
            }) {
                IconButton(onClick = onOpenNotifications) {
                    Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                }
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings")
            }
        }
    }
}

@Composable
private fun ProtectionStatusCard(weekCount: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.home_greeting),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.heightIn(min = 6.dp))
            Text(
                text = if (weekCount == 0)
                    "Tap below to check any suspicious message or link."
                else
                    "You've checked $weekCount thing${if (weekCount == 1) "" else "s"} this week.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun PrimaryActions(
    onCheckMessage: () -> Unit,
    onCheckLink: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ElevatedButton(
            onClick = onCheckMessage,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Icon(imageVector = Icons.Outlined.Sms, contentDescription = null)
            Spacer(Modifier.heightIn(min = 12.dp))
            Text(
                text = "  " + stringResource(R.string.home_check_message),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        OutlinedButton(
            onClick = onCheckLink,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Icon(imageVector = Icons.Outlined.Link, contentDescription = null)
            Spacer(Modifier.heightIn(min = 12.dp))
            Text(
                text = "  " + stringResource(R.string.home_check_link),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

private val timestampFormat = DateTimeFormatter.ofPattern("MMM d, h:mm a").withZone(ZoneId.systemDefault())

@Composable
private fun RecentActivityCard(recent: List<ScanResult>, onOpenAll: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        onClick = onOpenAll,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.History, contentDescription = null)
                Text(
                    text = "  Recent activity",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
            }
            Spacer(Modifier.heightIn(min = 12.dp))
            if (recent.isEmpty()) {
                Text(
                    text = stringResource(R.string.home_no_activity),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                recent.forEachIndexed { idx, scan ->
                    RecentRow(scan)
                    if (idx != recent.lastIndex) {
                        Spacer(Modifier.heightIn(min = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentRow(scan: ScanResult) {
    val color = when (scan.risk) {
        RiskLevel.SAFE -> MaterialTheme.colorScheme.primary
        RiskLevel.SUSPICIOUS -> MaterialTheme.colorScheme.tertiary
        RiskLevel.DANGEROUS -> MaterialTheme.colorScheme.error
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Column(
            modifier = Modifier
                .padding(start = 12.dp)
                .weight(1f),
        ) {
            Text(
                text = scan.text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = timestampFormat.format(scan.scannedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
