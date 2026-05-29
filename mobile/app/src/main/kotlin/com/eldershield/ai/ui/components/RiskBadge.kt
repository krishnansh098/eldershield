package com.eldershield.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eldershield.ai.R
import com.eldershield.ai.domain.model.RiskLevel
import com.eldershield.ai.ui.theme.DangerRed
import com.eldershield.ai.ui.theme.DangerRedLight
import com.eldershield.ai.ui.theme.SafeGreen
import com.eldershield.ai.ui.theme.SafeGreenLight
import com.eldershield.ai.ui.theme.WarmAmber
import com.eldershield.ai.ui.theme.WarmAmberLight

@Composable
fun RiskBadge(level: RiskLevel, modifier: Modifier = Modifier) {
    val (label, icon, bg, fg) = riskVisuals(level)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(bg, RoundedCornerShape(999.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { contentDescription = "Risk level: $label" },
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
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
        )
    }
}

private data class RiskVisuals(
    val label: String,
    val icon: ImageVector,
    val background: Color,
    val foreground: Color,
)

@Composable
private fun riskVisuals(level: RiskLevel): RiskVisuals = when (level) {
    RiskLevel.SAFE -> RiskVisuals(
        label = stringResource(R.string.risk_safe),
        icon = Icons.Outlined.CheckCircle,
        background = SafeGreenLight,
        foreground = SafeGreen,
    )
    RiskLevel.SUSPICIOUS -> RiskVisuals(
        label = stringResource(R.string.risk_suspicious),
        icon = Icons.Outlined.Warning,
        background = WarmAmberLight,
        foreground = WarmAmber,
    )
    RiskLevel.DANGEROUS -> RiskVisuals(
        label = stringResource(R.string.risk_dangerous),
        icon = Icons.Outlined.Error,
        background = DangerRedLight,
        foreground = DangerRed,
    )
}

