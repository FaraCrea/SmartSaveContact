package com.smartsave.contacts.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.usecase.ExtractAndStageCandidatesUseCase
import com.smartsave.contacts.numberengine.CandidateSourceHint
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Reads WhatsApp/WhatsApp Business notification content in real time — a lighter,
 * lower-risk alternative to AccessibilityService live-scanning (see
 * desain-arsitektur-teknikal.md section 3.5). WhatsApp shows the raw phone number
 * as the notification title precisely when the sender isn't already saved, which
 * is exactly the "unsaved number" signal this app is built to catch.
 *
 * Special access: user must enable this manually via
 * Settings > Apps > Special app access > Notification access — never auto-enabled.
 */
@AndroidEntryPoint
class WhatsAppNotificationListenerService : NotificationListenerService() {
    @Inject
    lateinit var extractAndStage: ExtractAndStageCandidatesUseCase

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName !in TARGET_PACKAGES) return

        val title = sbn.notification.extras.getCharSequence("android.title")?.toString().orEmpty()
        val text =
            (
                sbn.notification.extras.getCharSequence("android.bigText")
                    ?: sbn.notification.extras.getCharSequence("android.text")
            )?.toString().orEmpty()

        if (title.isBlank() && text.isBlank()) return

        serviceScope.launch {
            if (title.isNotBlank()) {
                extractAndStage(title, CaptureSource.NOTIFICATION, CandidateSourceHint.NOTIFICATION_TITLE)
            }
            if (text.isNotBlank()) {
                extractAndStage(text, CaptureSource.NOTIFICATION, CandidateSourceHint.PLAIN_TEXT)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private companion object {
        val TARGET_PACKAGES = setOf("com.whatsapp", "com.whatsapp.w4b")
    }
}
