package com.smartsave.contacts.navigation

sealed class Screen(
    val route: String,
) {
    data object Home : Screen("home")

    data object PasteText : Screen("paste_text")

    data object Ocr : Screen("ocr")

    data object Review : Screen("review")

    data object ShareCard : Screen("share_card")

    data object CallLog : Screen("call_log")

    data object NotificationCapture : Screen("notification_capture")

    data object SheetsSync : Screen("sheets_sync")

    data object AccessibilityCapture : Screen("accessibility_capture")

    data object NamingSettings : Screen("naming_settings")

    data object Settings : Screen("settings")

    data object Stats : Screen("stats")

    data object Onboarding : Screen("onboarding")

    data object History : Screen("history")
}
