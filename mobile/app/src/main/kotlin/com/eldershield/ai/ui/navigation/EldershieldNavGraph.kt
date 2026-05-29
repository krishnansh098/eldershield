package com.eldershield.ai.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.eldershield.ai.ui.RootViewModel
import com.eldershield.ai.ui.auth.ForgotPasswordScreen
import com.eldershield.ai.ui.auth.LoginScreen
import com.eldershield.ai.ui.auth.RegisterScreen
import com.eldershield.ai.ui.auth.ResetPasswordScreen
import com.eldershield.ai.ui.guardian.AddGuardianScreen
import com.eldershield.ai.ui.guardian.GuardianAlertsScreen
import com.eldershield.ai.ui.guardian.GuardiansScreen
import com.eldershield.ai.ui.guardian.LinkElderScreen
import com.eldershield.ai.ui.help.AboutScreen
import com.eldershield.ai.ui.help.HelpScreen
import com.eldershield.ai.ui.history.HistoryScreen
import com.eldershield.ai.ui.home.HomeScreen
import com.eldershield.ai.ui.notifications.NotificationsInboxScreen
import com.eldershield.ai.ui.onboarding.OnboardingHost
import com.eldershield.ai.ui.onboarding.OnboardingPagerScreen
import com.eldershield.ai.ui.onboarding.WelcomeScreen
import com.eldershield.ai.ui.scan.ScanScreen
import com.eldershield.ai.ui.settings.SettingsScreen
import com.eldershield.ai.ui.splash.SplashScreen
import com.eldershield.ai.ui.url_check.UrlCheckScreen

@Composable
fun EldershieldNavGraph(
    navController: NavHostController,
    rootViewModel: RootViewModel,
) {
    NavHost(
        navController = navController,
        startDestination = Destinations.SPLASH,
    ) {
        composable(Destinations.SPLASH) {
            SplashScreen(onFinished = {
                val seen = rootViewModel.seenOnboarding.value
                val signedIn = rootViewModel.isSignedIn
                val dest = when {
                    !seen -> Destinations.ONBOARDING_PAGER
                    signedIn -> Destinations.HOME
                    else -> Destinations.WELCOME
                }
                navController.navigate(dest) {
                    popUpTo(Destinations.SPLASH) { inclusive = true }
                    launchSingleTop = true
                }
            })
        }

        composable(Destinations.ONBOARDING_PAGER) {
            OnboardingPagerScreen(onFinish = {
                rootViewModel.markOnboardingSeen()
                navController.navigate(Destinations.WELCOME) {
                    popUpTo(Destinations.ONBOARDING_PAGER) { inclusive = true }
                    launchSingleTop = true
                }
            })
        }

        composable(Destinations.WELCOME) {
            WelcomeScreen(
                onSignIn = { navController.navigate(Destinations.LOGIN) },
                onCreateAccount = { navController.navigate(Destinations.REGISTER) },
                onUsePhone = { navController.navigate(Destinations.ONBOARDING) },
            )
        }
        composable(Destinations.LOGIN) {
            LoginScreen(
                onBack = { navController.popBackStack() },
                onSignedIn = {
                    navController.navigate(Destinations.HOME) {
                        popUpTo(Destinations.WELCOME) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onForgotPassword = { navController.navigate(Destinations.FORGOT_PASSWORD) },
                onCreateAccount = {
                    navController.navigate(Destinations.REGISTER) { launchSingleTop = true }
                },
            )
        }
        composable(Destinations.REGISTER) {
            RegisterScreen(
                onBack = { navController.popBackStack() },
                onRegistered = {
                    navController.navigate(Destinations.HOME) {
                        popUpTo(Destinations.WELCOME) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onSignIn = {
                    navController.navigate(Destinations.LOGIN) { launchSingleTop = true }
                },
            )
        }
        composable(Destinations.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onBack = { navController.popBackStack() },
                onEnterResetCode = { navController.navigate(Destinations.RESET_PASSWORD) },
            )
        }
        composable(Destinations.RESET_PASSWORD) {
            ResetPasswordScreen(
                onBack = { navController.popBackStack() },
                onDone = {
                    navController.navigate(Destinations.HOME) {
                        popUpTo(Destinations.WELCOME) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Destinations.ONBOARDING) {
            OnboardingHost(
                onSignedIn = {
                    navController.navigate(Destinations.HOME) {
                        popUpTo(Destinations.WELCOME) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Destinations.HOME) {
            HomeScreen(
                onCheckMessage = { navController.navigate(Destinations.SCAN) },
                onCheckLink = { navController.navigate(Destinations.URL_CHECK) },
                onOpenSettings = { navController.navigate(Destinations.SETTINGS) },
                onOpenHistory = { navController.navigate(Destinations.HISTORY) },
                onOpenNotifications = { navController.navigate(Destinations.NOTIFICATIONS_INBOX) },
            )
        }
        composable(Destinations.SCAN) {
            ScanScreen(onBack = { navController.popBackStack() })
        }
        composable(Destinations.URL_CHECK) {
            UrlCheckScreen(onBack = { navController.popBackStack() })
        }
        composable(Destinations.HISTORY) {
            HistoryScreen(onBack = { navController.popBackStack() })
        }
        composable(Destinations.NOTIFICATIONS_INBOX) {
            NotificationsInboxScreen(onBack = { navController.popBackStack() })
        }
        composable(Destinations.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenGuardians = { navController.navigate(Destinations.GUARDIANS) },
                onOpenNotifications = { navController.navigate(Destinations.NOTIFICATIONS_INBOX) },
                onOpenHelp = { navController.navigate(Destinations.HELP) },
                onOpenAbout = { navController.navigate(Destinations.ABOUT) },
                onSignedOut = {
                    navController.navigate(Destinations.WELCOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(Destinations.HELP) {
            HelpScreen(onBack = { navController.popBackStack() })
        }
        composable(Destinations.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
        composable(Destinations.GUARDIANS) {
            GuardiansScreen(
                onBack = { navController.popBackStack() },
                onAddGuardian = { navController.navigate(Destinations.ADD_GUARDIAN) },
                onLinkElder = { navController.navigate(Destinations.LINK_ELDER) },
                onOpenAlerts = { navController.navigate(Destinations.GUARDIAN_ALERTS) },
            )
        }
        composable(Destinations.ADD_GUARDIAN) {
            AddGuardianScreen(onBack = { navController.popBackStack() })
        }
        composable(Destinations.LINK_ELDER) {
            LinkElderScreen(
                onBack = { navController.popBackStack() },
                onLinked = { navController.popBackStack() },
            )
        }
        composable(Destinations.GUARDIAN_ALERTS) {
            GuardianAlertsScreen(onBack = { navController.popBackStack() })
        }
    }
}
