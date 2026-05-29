package com.eldershield.ai.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eldershield.ai.R

@Composable
fun OtpEntryScreen(
    phone: String,
    otp: String,
    onOtpChanged: (String) -> Unit,
    isLoading: Boolean,
    canVerify: Boolean,
    resendCooldown: Int,
    errorMessage: String?,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    onEditPhone: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.otp_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.otp_sent_to, phone),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onEditPhone) {
                Text(
                    text = stringResource(R.string.otp_wrong_number),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            OutlinedTextField(
                value = otp,
                onValueChange = onOtpChanged,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.otp_hint)) },
                textStyle = MaterialTheme.typography.headlineMedium,
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                enabled = !isLoading,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
            )

            errorMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.heightIn(min = 4.dp))

            Button(
                onClick = onVerify,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = canVerify,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.heightIn(min = 22.dp, max = 22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.otp_verify),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }

            TextButton(
                onClick = onResend,
                enabled = resendCooldown <= 0 && !isLoading,
            ) {
                val label = if (resendCooldown > 0)
                    stringResource(R.string.otp_resend_in, resendCooldown)
                else
                    stringResource(R.string.otp_resend)
                Text(label, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
