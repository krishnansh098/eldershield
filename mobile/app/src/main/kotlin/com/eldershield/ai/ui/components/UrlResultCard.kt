package com.eldershield.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.LightbulbCircle
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eldershield.ai.core.util.rememberTtsController
import com.eldershield.ai.domain.model.UrlRiskLevel
import com.eldershield.ai.domain.model.UrlScanResult
import com.eldershield.ai.ui.theme.DangerRed
import com.eldershield.ai.ui.theme.DangerRedLight
import com.eldershield.ai.ui.theme.SafeGreen
import com.eldershield.ai.ui.theme.SafeGreenLight
import com.eldershield.ai.ui.theme.WarmAmber
import com.eldershield.ai.ui.theme.WarmAmberLight

@Composable
fun UrlResultCard(
    result: UrlScanResult,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (label, icon, bg, fg) = visualsFor(result.risk)
    val container = when (result.risk) {
        UrlRiskLevel.SAFE -> MaterialTheme.colorScheme.surface
        UrlRiskLevel.SUSPICIOUS, UrlRiskLevel.UNKNOWN -> MaterialTheme.colorScheme.secondaryContainer
        UrlRiskLevel.DANGEROUS -> MaterialTheme.colorScheme.errorContainer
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
            // Risk badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(bg, RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(fg, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = bg,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.heightIn(min = 8.dp))
                Text("  $label", style = MaterialTheme.typography.labelLarge, color = fg)
            }

            // Matched-org chip (e.g. "Verified — HDFC Bank")
            result.matchedOrg?.let { org ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(SafeGreenLight, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = SafeGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.heightIn(min = 6.dp))
                    Text("  Real $org website", style = MaterialTheme.typography.labelLarge, color = SafeGreen)
                }
            }

            Text(
                text = headlineFor(result.risk),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )

            // The URL itself (truncated/monospaced)
            Text(
                text = result.url,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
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
                    Icon(imageVector = Icons.Outlined.LightbulbCircle, contentDescription = null)
                    Spacer(Modifier.heightIn(min = 8.dp))
                    Text("  " + result.safeAction, style = MaterialTheme.typography.bodyLarge)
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
                    Text("  Read aloud", style = MaterialTheme.typography.labelLarge)
                }
                TextButton(onClick = onDismiss) {
                    Text("Check another", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private fun buildSpoken(result: UrlScanResult): String = buildString {
    appendLine(headlineFor(result.risk))
    result.matchedOrg?.let { appendLine("This is the real $it website.") }
    result.reasons.forEach { appendLine(it) }
    if (result.safeAction.isNotBlank()) appendLine(result.safeAction)
}.trim()

private data class UrlVisuals(val label: String, val icon: ImageVector, val bg: Color, val fg: Color)

private fun visualsFor(level: UrlRiskLevel): UrlVisuals = when (level) {
    UrlRiskLevel.SAFE -> UrlVisuals("Safe", Icons.Outlined.CheckCircle, SafeGreenLight, SafeGreen)
    UrlRiskLevel.SUSPICIOUS -> UrlVisuals("Be careful", Icons.Outlined.Warning, WarmAmberLight, WarmAmber)
    UrlRiskLevel.DANGEROUS -> UrlVisuals("Danger", Icons.Outlined.Error, DangerRedLight, DangerRed)
    UrlRiskLevel.UNKNOWN -> UrlVisuals("Not sure", Icons.AutoMirrored.Outlined.HelpOutline, WarmAmberLight, WarmAmber)
}

private fun headlineFor(level: UrlRiskLevel): String = when (level) {
    UrlRiskLevel.SAFE -> "This link looks safe."
    UrlRiskLevel.SUSPICIOUS -> "Be careful with this link."
    UrlRiskLevel.DANGEROUS -> "Do not open this link."
    UrlRiskLevel.UNKNOWN -> "We couldn't check this link."
}
