package com.eldershield.ai.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.LightbulbCircle
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eldershield.ai.core.util.rememberTtsController
import com.eldershield.ai.domain.model.RiskLevel
import com.eldershield.ai.domain.model.ScanResult
import com.eldershield.ai.domain.model.ScanSource
import com.eldershield.ai.ui.theme.WarmAmber
import com.eldershield.ai.ui.theme.WarmAmberLight

@Composable
fun ResultCard(
    result: ScanResult,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = when (result.risk) {
        RiskLevel.SAFE       -> MaterialTheme.colorScheme.surface
        RiskLevel.SUSPICIOUS -> MaterialTheme.colorScheme.secondaryContainer
        RiskLevel.DANGEROUS  -> MaterialTheme.colorScheme.errorContainer
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top row: risk band + sender chip side by side
            Row(verticalAlignment = Alignment.CenterVertically) {
                RiskBadge(level = result.risk)
            }
            result.senderVerdict?.let { verdict ->
                SenderChip(verdict = verdict)
            }
            if (result.source == ScanSource.OFFLINE) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(WarmAmberLight, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = WarmAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "  Offline scan",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmAmber,
                    )
                }
            }

            Text(
                text = headlineFor(result.risk),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )

            if (result.reasons.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    result.reasons.forEach { reason ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text("•  ", style = MaterialTheme.typography.bodyLarge)
                            Text(reason, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            if (result.safeAction.isNotBlank()) {
                Spacer(Modifier.heightIn(min = 4.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Outlined.LightbulbCircle,
                        contentDescription = null,
                    )
                    Spacer(Modifier.heightIn(min = 8.dp))
                    Text(
                        text = "  " + result.safeAction,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            val tts = rememberTtsController()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { tts.speak(buildSpoken(result)) }) {
                    Icon(imageVector = Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null)
                    Text(
                        text = "  Read aloud",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Check another",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

private fun headlineFor(level: RiskLevel): String = when (level) {
    RiskLevel.SAFE       -> "This looks safe."
    RiskLevel.SUSPICIOUS -> "Be careful with this."
    RiskLevel.DANGEROUS  -> "This is dangerous."
}

private fun buildSpoken(result: ScanResult): String = buildString {
    appendLine(headlineFor(result.risk))
    result.reasons.forEach { appendLine(it) }
    if (result.safeAction.isNotBlank()) appendLine(result.safeAction)
}.trim()
