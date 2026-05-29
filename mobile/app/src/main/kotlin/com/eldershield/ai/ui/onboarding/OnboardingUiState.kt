package com.eldershield.ai.ui.onboarding

data class OnboardingUiState(
    val phone: String = "",
    val otp: String = "",
    val phoneSubmitted: Boolean = false,        // moves the flow from Phone → OTP
    val isRequestingOtp: Boolean = false,
    val isVerifying: Boolean = false,
    val resendCooldownSeconds: Int = 0,         // counts down to 0; 0 means resend allowed
    val errorMessage: String? = null,
    val signedIn: Boolean = false,              // signal to nav to leave onboarding
) {
    val canSubmitPhone: Boolean
        get() = phone.filter { it.isDigit() }.length in 10..15 && !isRequestingOtp
    val canVerify: Boolean
        get() = otp.filter { it.isDigit() }.length == 6 && !isVerifying
}
