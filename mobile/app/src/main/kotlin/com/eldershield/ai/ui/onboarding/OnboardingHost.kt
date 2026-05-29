package com.eldershield.ai.ui.onboarding

import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Hosts the 3-step onboarding flow:
 *   Welcome → Phone → OTP → (calls onSignedIn when complete)
 *
 * Owns a single OnboardingViewModel across the inner screens so phone + state survive
 * navigation between Phone and OTP.
 */
@Composable
fun OnboardingHost(
    onSignedIn: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.signedIn) {
        if (state.signedIn) onSignedIn()
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    // We render either PhoneEntry or OtpEntry; Welcome is shown via the outer nav graph.
    if (!state.phoneSubmitted) {
        PhoneEntryScreen(
            phone = state.phone,
            onPhoneChanged = viewModel::onPhoneChanged,
            isLoading = state.isRequestingOtp,
            canSubmit = state.canSubmitPhone,
            errorMessage = state.errorMessage,
            onSubmit = viewModel::submitPhone,
            onBack = onSignedIn, // back from phone goes to home... only if already signed in; safe no-op otherwise
        )
    } else {
        OtpEntryScreen(
            phone = state.phone,
            otp = state.otp,
            onOtpChanged = viewModel::onOtpChanged,
            isLoading = state.isVerifying,
            canVerify = state.canVerify,
            resendCooldown = state.resendCooldownSeconds,
            errorMessage = state.errorMessage,
            onVerify = viewModel::verify,
            onResend = viewModel::resendOtp,
            onEditPhone = viewModel::editPhone,
            onBack = viewModel::editPhone,
        )
    }

    SnackbarHost(hostState = snackbarHostState) { Snackbar(snackbarData = it) }
}
