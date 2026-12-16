package com.smartsave.contacts.accessibility

import android.accessibilityservice.AccessibilityService
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.app.NotificationCompat
import com.smartsave.contacts.MainActivity
import com.smartsave.contacts.BuildConfig
import com.smartsave.contacts.R
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.usecase.ExtractAndStageCandidatesUseCase
import com.smartsave.contacts.numberengine.CandidateSourceHint
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import javax.inject.Inject

/**
 * Reads the WhatsApp chat list while the user scrolls, so unsaved numbers
 * (WhatsApp shows the raw phone number as the chat title when the contact
 * isn't saved) get captured in bulk — the actual behavior requested, as
 * opposed to the one-at-a-time capture of Phase 0/1. See
 * desain-arsitektur-teknikal.md section 3.3 for the throttling/diff-cache
 * design this follows.
 *
 * Special access: user must enable manually via Settings > Accessibility —
 * never auto-enabled, always user-initiated, can be turned off any time.
 */
@AndroidEntryPoint
class WhatsAppAccessibilityService : AccessibilityService() {
    @Inject
    lateinit var extractAndStage: ExtractAndStageCandidatesUseCase

    @Inject
    lateinit var userPreferences: UserPreferences

    @Volatile
    private var scanEnabled = true

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pollingJob: Job? = null
    private var lastEventAt = 0L
    private var lastContentHash: Int? = null
    private var sessionCapturedCount = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        // Home-screen switch pauses/resumes scanning without leaving the app.
        serviceScope.launch {
            userPreferences.liveScanEnabled.collect { enabled ->
                scanEnabled = enabled
                if (!enabled) pollingJob?.cancel()
                showOngoingNotification()
            }
        }
        showOngoingNotification()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!scanEnabled || event.packageName == null || event.packageName !in TARGET_PACKAGES) return

        // Real-device testing showed pure event-driven debounce/throttle misses
        // most of a fast continuous scroll — RecyclerView-style lists don't
        // reliably fire typeWindowContentChanged for every recycled row, and
        // whichever events DO fire can be sparse. So instead of reasoning about
        // exact event semantics, ANY event from WhatsApp just keeps a polling
        // loop alive that re-reads the screen on a fixed cadence — correctness
        // no longer depends on guessing which event types matter.
        lastEventAt = System.currentTimeMillis()
        if (pollingJob?.isActive != true) {
            pollingJob =
                serviceScope.launch {
                    while (isActive) {
                        processActiveScreen()
                        delay(POLL_INTERVAL_MS)
                        if (System.currentTimeMillis() - lastEventAt > IDLE_TIMEOUT_MS) {
                            break
                        }
                    }
                }
        }
    }

    private suspend fun processActiveScreen() {
        val root = rootInActiveWindow ?: return

        val texts = mutableListOf<String>()
        collectText(root, texts, depth = 0)
        val combined = texts.joinToString("\n")
        if (combined.isBlank()) return

        // Diff-cache: skip re-processing a screen whose visible text hasn't
        // meaningfully changed (e.g. a blinking cursor, minor scroll jitter).
        val hash = combined.hashCode()
        if (hash == lastContentHash) return
        lastContentHash = hash

        val found =
            extractAndStage(combined, CaptureSource.ACCESSIBILITY, CandidateSourceHint.ACCESSIBILITY_SCREEN) {
                // Debug lines can contain numbers read from WhatsApp: keep them out of release logs.
                if (BuildConfig.DEBUG) Log.d(TAG, it)
            }
        if (BuildConfig.DEBUG) Log.d(TAG, "processActiveScreen: nodesRead=${texts.size} newCandidates=${found.size}")
        if (found.isNotEmpty()) {
            sessionCapturedCount += found.size
            showOngoingNotification()
        }
    }

    private fun collectText(
        node: AccessibilityNodeInfo?,
        out: MutableList<String>,
        depth: Int,
    ) {
        if (node == null || depth > MAX_DEPTH || out.size > MAX_NODES) return
        // WhatsApp sometimes merges a chat row's accessible label (name/number +
        // preview) into the row container's contentDescription instead of putting
        // it on a child TextView's plain text — reading only .text silently missed
        // those rows entirely.
        node.text?.let { if (it.isNotBlank()) out += it.toString() }
        node.contentDescription?.let { if (it.isNotBlank()) out += it.toString() }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), out, depth + 1)
        }
        @Suppress("DEPRECATION")
        node.recycle()
    }

    private fun showOngoingNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.accessibility_notification_channel_name),
                    NotificationManager.IMPORTANCE_MIN,
                )
            manager?.createNotificationChannel(channel)
        }

        val openAppIntent =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )

        val notification =
            NotificationCompat
                .Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_scan)
                .setContentTitle(getString(R.string.accessibility_notification_title))
                .setContentText(
                    if (!scanEnabled) {
                        getString(R.string.accessibility_notification_paused)
                    } else if (sessionCapturedCount > 0) {
                        getString(R.string.accessibility_notification_count, sessionCapturedCount)
                    } else {
                        getString(R.string.accessibility_notification_text)
                    },
                )
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setContentIntent(openAppIntent)
                .build()

        manager?.notify(NOTIFICATION_ID, notification)
    }

    override fun onInterrupt() {
        clearOngoingNotification()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        clearOngoingNotification()
    }

    private fun clearOngoingNotification() {
        getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }

    private companion object {
        const val TAG = "SmartSaveA11y"
        val TARGET_PACKAGES = setOf("com.whatsapp", "com.whatsapp.w4b")
        const val POLL_INTERVAL_MS = 400L
        const val IDLE_TIMEOUT_MS = 3000L
        const val MAX_DEPTH = 40
        const val MAX_NODES = 1200
        const val CHANNEL_ID = "smartsave_accessibility_active"
        const val NOTIFICATION_ID = 42
    }
}
