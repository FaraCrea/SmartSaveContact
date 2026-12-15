package com.smartsave.contacts.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smartsave.contacts.domain.naming.NameSuffixStyle
import com.smartsave.contacts.domain.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "smartsave_prefs")

@Singleton
class UserPreferences
    @Inject
    constructor(
        @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    ) {
        suspend fun getDefaultRegion(): String = context.dataStore.data.first()[DEFAULT_REGION_KEY] ?: "ID"

        suspend fun setDefaultRegion(regionIso: String) {
            context.dataStore.edit { it[DEFAULT_REGION_KEY] = regionIso }
        }

        suspend fun getNamePrefix(): String = context.dataStore.data.first()[NAME_PREFIX_KEY] ?: "Lead-"

        suspend fun setNamePrefix(prefix: String) {
            context.dataStore.edit { it[NAME_PREFIX_KEY] = prefix }
        }

        suspend fun getNameSuffixStyle(): NameSuffixStyle =
            context.dataStore.data.first()[NAME_SUFFIX_STYLE_KEY]?.let {
                runCatching { NameSuffixStyle.valueOf(it) }.getOrNull()
            } ?: NameSuffixStyle.LAST_DIGITS

        suspend fun setNameSuffixStyle(style: NameSuffixStyle) {
            context.dataStore.edit { it[NAME_SUFFIX_STYLE_KEY] = style.name }
        }

        suspend fun getExportFileBaseName(): String =
            context.dataStore.data.first()[EXPORT_FILE_BASE_NAME_KEY] ?: "smartsave_contacts"

        suspend fun setExportFileBaseName(baseName: String) {
            context.dataStore.edit { it[EXPORT_FILE_BASE_NAME_KEY] = baseName }
        }

        suspend fun getOwnName(): String = context.dataStore.data.first()[OWN_NAME_KEY] ?: ""

        suspend fun getOwnNumber(): String = context.dataStore.data.first()[OWN_NUMBER_KEY] ?: ""

        suspend fun setOwnCard(
            name: String,
            number: String,
        ) {
            context.dataStore.edit {
                it[OWN_NAME_KEY] = name
                it[OWN_NUMBER_KEY] = number
            }
        }

        suspend fun getSheetsSpreadsheetId(): String = context.dataStore.data.first()[SHEETS_SPREADSHEET_ID_KEY] ?: ""

        suspend fun setSheetsSpreadsheetId(id: String) {
            context.dataStore.edit { it[SHEETS_SPREADSHEET_ID_KEY] = id }
        }

        // Reactive (not first()-based like the getters above): the Settings screen
        // needs the app theme to recompose immediately when this changes, without
        // an Activity restart.
        val themeMode: Flow<ThemeMode> =
            context.dataStore.data.map { prefs ->
                prefs[THEME_MODE_KEY]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
            }

        suspend fun setThemeMode(mode: ThemeMode) {
            context.dataStore.edit { it[THEME_MODE_KEY] = mode.name }
        }

        /**
         * In-app pause switch for Live Scan. Android never lets an app turn its own
         * AccessibilityService on/off, so the home-screen switch toggles THIS flag
         * once the user has granted the service in system Settings: the service
         * stays enabled but ignores screens while this is false.
         */
        val liveScanEnabled: Flow<Boolean> = context.dataStore.data.map { it[LIVE_SCAN_ENABLED_KEY] ?: true }

        suspend fun setLiveScanEnabled(enabled: Boolean) {
            context.dataStore.edit { it[LIVE_SCAN_ENABLED_KEY] = enabled }
        }

        // --- Onboarding ---
        val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDING_DONE_KEY] ?: false }

        suspend fun setOnboardingDone(done: Boolean) {
            context.dataStore.edit { it[ONBOARDING_DONE_KEY] = done }
        }

        // --- Contact label (group) applied to every directly-saved contact ---
        suspend fun isContactLabelEnabled(): Boolean = context.dataStore.data.first()[LABEL_ENABLED_KEY] ?: true

        suspend fun getContactLabel(): String = context.dataStore.data.first()[LABEL_NAME_KEY] ?: DEFAULT_CONTACT_LABEL

        suspend fun setContactLabel(
            enabled: Boolean,
            label: String,
        ) {
            context.dataStore.edit {
                it[LABEL_ENABLED_KEY] = enabled
                it[LABEL_NAME_KEY] = label.ifBlank { DEFAULT_CONTACT_LABEL }
            }
        }

        // --- Auto-save rules (off by default) ---
        data class AutoSaveRules(
            val enabled: Boolean = false,
            val minConfidence: Int = 80,
            val dailyLimit: Int = 50,
        )

        suspend fun getAutoSaveRules(): AutoSaveRules {
            val prefs = context.dataStore.data.first()
            return AutoSaveRules(
                enabled = prefs[AUTO_SAVE_ENABLED_KEY] ?: false,
                minConfidence = prefs[AUTO_SAVE_MIN_CONFIDENCE_KEY] ?: 80,
                dailyLimit = prefs[AUTO_SAVE_DAILY_LIMIT_KEY] ?: 50,
            )
        }

        suspend fun setAutoSaveRules(rules: AutoSaveRules) {
            context.dataStore.edit {
                it[AUTO_SAVE_ENABLED_KEY] = rules.enabled
                it[AUTO_SAVE_MIN_CONFIDENCE_KEY] = rules.minConfidence.coerceIn(50, 100)
                it[AUTO_SAVE_DAILY_LIMIT_KEY] = rules.dailyLimit.coerceIn(1, 1000)
            }
        }

        /** How many contacts auto-save already wrote on [dayKey] (e.g. "2026-10-10"). */
        suspend fun getAutoSavedToday(dayKey: String): Int {
            val prefs = context.dataStore.data.first()
            return if (prefs[AUTO_SAVE_DAY_KEY] == dayKey) prefs[AUTO_SAVE_COUNT_KEY] ?: 0 else 0
        }

        suspend fun addAutoSavedToday(
            dayKey: String,
            added: Int,
        ) {
            context.dataStore.edit {
                val current = if (it[AUTO_SAVE_DAY_KEY] == dayKey) it[AUTO_SAVE_COUNT_KEY] ?: 0 else 0
                it[AUTO_SAVE_DAY_KEY] = dayKey
                it[AUTO_SAVE_COUNT_KEY] = current + added
            }
        }

        // --- Self-update ---
        suspend fun isAutoUpdateCheckEnabled(): Boolean = context.dataStore.data.first()[AUTO_UPDATE_KEY] ?: true

        val autoUpdateCheck: Flow<Boolean> = context.dataStore.data.map { it[AUTO_UPDATE_KEY] ?: true }

        suspend fun setAutoUpdateCheckEnabled(enabled: Boolean) {
            context.dataStore.edit { it[AUTO_UPDATE_KEY] = enabled }
        }

        suspend fun getLastUpdateCheck(): Long = context.dataStore.data.first()[LAST_UPDATE_CHECK_KEY] ?: 0L

        suspend fun setLastUpdateCheck(millis: Long) {
            context.dataStore.edit { it[LAST_UPDATE_CHECK_KEY] = millis }
        }

        companion object {
            const val DEFAULT_CONTACT_LABEL = "SmartSave"

            private val AUTO_UPDATE_KEY = booleanPreferencesKey("auto_update_check")
            private val LAST_UPDATE_CHECK_KEY = androidx.datastore.preferences.core.longPreferencesKey("last_update_check")

            private val LIVE_SCAN_ENABLED_KEY = booleanPreferencesKey("live_scan_enabled")
            private val ONBOARDING_DONE_KEY = booleanPreferencesKey("onboarding_done")
            private val LABEL_ENABLED_KEY = booleanPreferencesKey("contact_label_enabled")
            private val LABEL_NAME_KEY = stringPreferencesKey("contact_label_name")
            private val AUTO_SAVE_ENABLED_KEY = booleanPreferencesKey("auto_save_enabled")
            private val AUTO_SAVE_MIN_CONFIDENCE_KEY = intPreferencesKey("auto_save_min_confidence")
            private val AUTO_SAVE_DAILY_LIMIT_KEY = intPreferencesKey("auto_save_daily_limit")
            private val AUTO_SAVE_DAY_KEY = stringPreferencesKey("auto_save_day")
            private val AUTO_SAVE_COUNT_KEY = intPreferencesKey("auto_save_count")
            private val DEFAULT_REGION_KEY = stringPreferencesKey("default_region")
            private val NAME_PREFIX_KEY = stringPreferencesKey("name_prefix")
            private val NAME_SUFFIX_STYLE_KEY = stringPreferencesKey("name_suffix_style")
            private val EXPORT_FILE_BASE_NAME_KEY = stringPreferencesKey("export_file_base_name")
            private val OWN_NAME_KEY = stringPreferencesKey("own_name")
            private val OWN_NUMBER_KEY = stringPreferencesKey("own_number")
            private val SHEETS_SPREADSHEET_ID_KEY = stringPreferencesKey("sheets_spreadsheet_id")
            private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        }
    }
