package com.smartsave.contacts.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.settings.ThemeMode
import com.smartsave.contacts.util.AppLocale
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import com.smartsave.contacts.export.BackupCodec
import com.smartsave.contacts.update.UpdateChecker
import com.smartsave.contacts.update.UpdateInfo
import com.smartsave.contacts.update.UpdateState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AppLanguage(val tag: String) { INDONESIAN("id"), ENGLISH("en") }

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val userPreferences: UserPreferences,
        private val repository: ContactCandidateRepository,
        private val updateChecker: UpdateChecker,
        @ApplicationContext private val context: Context,
    ) : ViewModel() {
        sealed interface BackupNotice {
            data class Restored(
                val added: Int,
                val skipped: Int,
            ) : BackupNotice

            data object Invalid : BackupNotice

            data object NothingToBackUp : BackupNotice
        }

        private val _backupNotice = MutableStateFlow<BackupNotice?>(null)
        val backupNotice: StateFlow<BackupNotice?> = _backupNotice.asStateFlow()

        val updateState: StateFlow<UpdateState> = updateChecker.state

        val autoUpdateCheck: StateFlow<Boolean> =
            userPreferences.autoUpdateCheck.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

        fun setAutoUpdateCheck(enabled: Boolean) {
            viewModelScope.launch { userPreferences.setAutoUpdateCheckEnabled(enabled) }
        }

        fun checkUpdateNow() {
            viewModelScope.launch { updateChecker.checkIfDue(force = true) }
        }

        fun installUpdate(info: UpdateInfo) {
            viewModelScope.launch { updateChecker.downloadAndInstall(info) }
        }

        fun retryInstall() = updateChecker.retryInstall()

        fun consumeBackupNotice() {
            _backupNotice.value = null
        }

        /** Returns null (and shows a notice) when there is nothing to back up yet. */
        suspend fun buildBackupJson(): String? {
            val all = repository.observeAll().first()
            if (all.isEmpty()) {
                _backupNotice.value = BackupNotice.NothingToBackUp
                return null
            }
            return BackupCodec.encode(all)
        }

        /** Merge-restore: numbers already in the list are kept as they are. */
        fun restoreFromJson(json: String) {
            viewModelScope.launch {
                val items = BackupCodec.decode(json)
                if (items == null) {
                    _backupNotice.value = BackupNotice.Invalid
                    return@launch
                }
                val known = repository.getAllKnownE164s().toHashSet()
                val fresh = items.filter { it.e164 !in known }
                repository.upsertAll(fresh)
                _backupNotice.value = BackupNotice.Restored(added = fresh.size, skipped = items.size - fresh.size)
            }
        }

        val themeMode: StateFlow<ThemeMode> =
            userPreferences.themeMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

        fun setThemeMode(mode: ThemeMode) {
            viewModelScope.launch { userPreferences.setThemeMode(mode) }
        }

        fun currentLanguage(): AppLanguage {
            // No explicit override yet (first launch) must NOT default to
            // Indonesian — that would show the wrong radio selected whenever
            // the device's system language is actually English. Fall back to
            // whatever locale is actually resolved right now instead.
            val tag = AppLocale.getLanguageTag(context) ?: java.util.Locale.getDefault().language
            return if (tag == AppLanguage.ENGLISH.tag) AppLanguage.ENGLISH else AppLanguage.INDONESIAN
        }

        /**
         * See [AppLocale] for why this isn't AppCompatDelegate or the system
         * LocaleManager — both were verified broken/unavailable for this
         * app's setup on real hardware. The caller must recreate() the
         * Activity after this for the change to actually render — writing
         * the preference alone does nothing until attachBaseContext() re-runs.
         */
        fun setLanguage(language: AppLanguage) {
            AppLocale.setLanguageTag(context, language.tag)
        }
    }
