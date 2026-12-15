package com.smartsave.contacts.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.smartsave.contacts.ui.sheetssync.SheetsSyncScreen

/** Real implementation, compiled only into the "full" edition. */
fun NavGraphBuilder.sheetsRoutes(navController: NavHostController) {
    composable(Screen.SheetsSync.route) {
        SheetsSyncScreen(onBack = { navController.popBackStack() })
    }
}
