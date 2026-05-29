package com.eldershield.ai.ui.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun HelpScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Help & Support") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HelpCard(
                title = "How does ElderShield decide if a message is safe?",
                body = "We check three things at the same time: an on-device model that flags scam-like wording, a check of the sender against known banks and known scam patterns, and an AI explanation written in plain language. Then we combine the three into a single calm verdict: Safe, Be Careful, or Danger.",
            )
            HelpCard(
                title = "How do I check a message?",
                body = "From Home, tap 'Check a message'. Paste the text exactly as you received it. If you also have the phone number or email the message came from, type that in the 'From' field too — it makes the check much more accurate.",
            )
            HelpCard(
                title = "How do I check a link?",
                body = "From Home, tap 'Check a link'. Paste the web address. We look at things like fake bank lookalikes, hidden redirect tricks, and Google's Safe Browsing list. If anything looks off, we'll tell you why.",
            )
            HelpCard(
                title = "What does 'Offline scan' mean?",
                body = "If your phone isn't connected to the internet, ElderShield still runs a smaller check on your device. It's a safety net — re-check when you're back online for a deeper review.",
            )
            HelpCard(
                title = "What is a Guardian?",
                body = "A guardian is a trusted family member who can be notified if ElderShield catches a dangerous scam aimed at you. You add them by sharing a 6-digit code from Settings → Guardians.",
            )
            HelpCard(
                title = "Did you receive my reset email?",
                body = "When you ask to reset your password, we always say 'check your email' — even if no account uses that address. This is on purpose: it stops bad people from finding out which emails are registered.",
            )
            HelpCard(
                title = "Common scams we see",
                body = "• 'Your account is blocked, share your OTP.' Real banks never ask for your OTP.\n• 'You've won a prize, click here.' If you didn't enter, you didn't win.\n• 'KYC update required.' Real KYC happens at your bank branch, not on a link.\n• 'Customer care' numbers from a Google search — many are fake. Use the number on the back of your card.",
            )
            HelpCard(
                title = "Privacy",
                body = "Your scans and notifications stay on this phone unless you've linked a guardian. When you link one, only short, redacted summaries go to them — not your full message. OTPs and card numbers are removed before anything leaves your phone.",
            )
            Spacer(Modifier.heightIn(min = 8.dp))
            Text(
                text = "Still stuck? Email us at help@eldershield.app (mock during beta — we're listening but not replying yet).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.heightIn(min = 24.dp))
        }
    }
}

@Composable
private fun HelpCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
