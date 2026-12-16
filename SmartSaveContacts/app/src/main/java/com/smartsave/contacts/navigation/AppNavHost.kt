package com.smartsave.contacts.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartsave.contacts.ui.calllog.CallLogScreen
import com.smartsave.contacts.ui.history.HistoryScreen
import com.smartsave.contacts.ui.home.HomeScreen
import com.smartsave.contacts.ui.namingsettings.NamingSettingsScreen
import com.smartsave.contacts.ui.notification.NotificationCaptureScreen
import com.smartsave.contacts.ui.ocr.OcrScreen
import com.smartsave.contacts.ui.pastetext.PasteTextScreen
import com.smartsave.contacts.ui.review.ReviewScreen
import com.smartsave.contacts.ui.settings.SettingsScreen
import com.smartsave.contacts.ui.onboarding.OnboardingScreen
import com.smartsave.contacts.ui.sharecard.ShareCardScreen
import com.smartsave.contacts.ui.stats.StatsScreen

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Home.route,
    onOnboardingFinished: () -> Unit = {},
    openReviewOnStart: Boolean = false,
) {
    // Survives rotation, so the jump to Review happens once per launch.
    var reviewOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openReviewOnStart) {
        if (openReviewOnStart && !reviewOpened) {
            reviewOpened = true
            navController.navigate(Screen.Review.route) { launchSingleTop = true }
        }
    }
    NavHost(navController = navController, startDestination = startDestination) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinished = {
                    onOnboardingFinished()
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                },
            )
        }
        composable(Screen.Stats.route) {
            StatsScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigate = { route -> navController.navigate(route) },
            )
        }
        composable(Screen.PasteText.route) {
            PasteTextScreen(
                onExtracted = { navController.navigate(Screen.Review.route) { launchSingleTop = true } },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.Ocr.route) {
            OcrScreen(
                onExtracted = { navController.navigate(Screen.Review.route) { launchSingleTop = true } },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.Review.route) {
            ReviewScreen(
                onBack = { navController.popBackStack() },
                onOpenHistory = { navController.navigate(Screen.History.route) },
            )
        }
        composable(Screen.History.route) {
            HistoryScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.ShareCard.route) {
            ShareCardScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.CallLog.route) {
            CallLogScreen(
                onExtracted = { navController.navigate(Screen.Review.route) { launchSingleTop = true } },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.NotificationCapture.route) {
            NotificationCaptureScreen(onBack = { navController.popBackStack() })
        }
        sheetsRoutes(navController)
        accessibilityRoutes(navController)
        composable(Screen.NamingSettings.route) {
            NamingSettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
