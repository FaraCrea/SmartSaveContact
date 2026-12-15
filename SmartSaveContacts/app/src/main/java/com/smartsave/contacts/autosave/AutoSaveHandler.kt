package com.smartsave.contacts.autosave

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import com.smartsave.contacts.export.ContactsProviderWriter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Rule-based auto-save: when enabled in settings, freshly captured numbers that
 * are brand new, confident enough, and within today's limit are written straight
 * to the Contacts app. Off by default; needs WRITE_CONTACTS to already be granted
 * (it never prompts from a background service).
 */
@Singleton
class AutoSaveHandler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val writer: ContactsProviderWriter,
        private val userPreferences: UserPreferences,
        private val repository: ContactCandidateRepository,
    ) {
        // Notification listener and accessibility service can stage at the same
        // moment; serialize so the daily limit and "still pending" checks hold.
        private val mutex = Mutex()

        suspend fun handle(staged: List<ContactCandidate>) {
            if (staged.isEmpty()) return
            val rules = userPreferences.getAutoSaveRules()
            if (!rules.enabled) return
            val granted =
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) ==
                    PackageManager.PERMISSION_GRANTED
            if (!granted) return

            mutex.withLock {
                val day = LocalDate.now().toString()
                val remaining = rules.dailyLimit - userPreferences.getAutoSavedToday(day)
                if (remaining <= 0) return

                val stillPending = repository.observeByStatus(CandidateStatus.PENDING).first().map { it.id }.toSet()
                val eligible =
                    staged
                        .filter { it.id in stillPending && it.matchStatus == MatchStatus.NEW && it.confidence >= rules.minConfidence }
                        .take(remaining)
                if (eligible.isEmpty()) return

                val label = if (userPreferences.isContactLabelEnabled()) userPreferences.getContactLabel() else null
                val saved =
                    writer.saveDirectly(
                        eligible,
                        userPreferences.getNamePrefix(),
                        userPreferences.getNameSuffixStyle(),
                        label,
                    )
                if (saved.isNotEmpty()) {
                    repository.updateStatuses(saved.map { it.id }, CandidateStatus.SAVED)
                    userPreferences.addAutoSavedToday(day, saved.size)
                }
            }
        }
    }
