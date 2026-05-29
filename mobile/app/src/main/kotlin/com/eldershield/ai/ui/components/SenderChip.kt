package com.eldershield.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.eldershield.ai.domain.model.SenderVerdict
import com.eldershield.ai.ui.theme.DangerRed
import com.eldershield.ai.ui.theme.DangerRedLight
import com.eldershield.ai.ui.theme.SafeGreen
import com.eldershield.ai.ui.theme.SafeGreenLight
import com.eldershield.ai.ui.theme.WarmAmber
import com.eldershield.ai.ui.theme.WarmAmberLight

@Composable
fun SenderChip(verdict: SenderVerdict, modifier: Modifier = Modifier) {
    val v = visualsFor(verdict)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(v.background, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = v.icon,
            contentDescription = null,
            tint = v.foreground,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = v.label,
            style = MaterialTheme.typography.labelLarge,
            color = v.foreground,
        )
    }
}

private data class Visuals(
    val label: String,
    val icon: ImageVector,
    val background: Color,
    val foreground: Color,
)

@Composable
private fun visualsFor(verdict: SenderVerdict): Visuals = when (verdict.verdict) {
    "verified" -> Visuals(
        label = verdict.knownOrg?.let { "Verified — $it" } ?: "Verified sender",
        icon = Icons.Outlined.VerifiedUser,
        background = SafeGreenLight,
        foreground = SafeGreen,
    )
    "lookalike" -> Visuals(
        label = verdict.knownOrg?.let { "Pretending to be $it" } ?: "Lookalike sender",
        icon = Icons.Outlined.Block,
        background = DangerRedLight,
        foreground = DangerRed,
    )
    "freemail_impersonator" -> Visuals(
        label = verdict.matchedAgainst?.let { "Free email pretending to be ${it.uppercase()}" }
            ?: "Free email impersonator",
        icon = Icons.Outlined.Block,
        background = DangerRedLight,
        foreground = DangerRed,
    )
    "untrusted_mobile" -> Visuals(
        label = "From a mobile number",
        icon = Icons.Outlined.PhoneAndroid,
        background = WarmAmberLight,
        foreground = WarmAmber,
    )
    "unknown" -> Visuals(
        label = "Sender not recognized",
        icon = Icons.AutoMirrored.Outlined.HelpOutline,
        background = WarmAmberLight,
        foreground = WarmAmber,
    )
    else -> Visuals(
        label = "Sender check unavailable",
        icon = Icons.Outlined.Warning,
        background = WarmAmberLight,
        foreground = WarmAmber,
    )
}
