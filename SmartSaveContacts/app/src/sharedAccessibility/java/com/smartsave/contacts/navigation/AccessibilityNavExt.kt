package com.smartsave.contacts.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.smartsave.contacts.ui.accessibility.AccessibilityCaptureScreen

/** Real implementation, compiled only into the "full" and "accessibilityOnly" editions. */
fun NavGraphBuilder.accessibilityRoutes(navController: NavHostController) {
    composable(Screen.AccessibilityCapture.route) {
        AccessibilityCaptureScreen(onBack = { navController.popBackStack() })
    }
}
