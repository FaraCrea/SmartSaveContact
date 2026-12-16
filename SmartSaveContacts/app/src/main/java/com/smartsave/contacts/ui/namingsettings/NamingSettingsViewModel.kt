package com.smartsave.contacts.ui.namingsettings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.naming.NameSuffixStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NamingSettingsUiState(
    val prefix: String = "Lead-",
    val suffixStyle: NameSuffixStyle = NameSuffixStyle.LAST_DIGITS,
    val exportFileBaseName: String = "smartsave_contacts",
    val labelEnabled: Boolean = true,
    val label: String = UserPreferences.DEFAULT_CONTACT_LABEL,
    val autoSaveEnabled: Boolean = false,
    val autoSaveMinConfidence: Int = 80,
    val autoSaveDailyLimit: Int = 50,
    val saved: Boolean = false,
)

@HiltViewModel
class NamingSettingsViewModel
    @Inject
    constructor(
        private val userPreferences: UserPreferences,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(NamingSettingsUiState())
        val uiState: StateFlow<NamingSettingsUiState> = _uiState.asStateFlow()

        /** False until stored values are loaded, so an early edit can't overwrite them with defaults. */
        private var loaded = false
        private var saveJob: Job? = null

        init {
            viewModelScope.launch {
                val rules = userPreferences.getAutoSaveRules()
                _uiState.value =
                    NamingSettingsUiState(
                        prefix = userPreferences.getNamePrefix(),
                        suffixStyle = userPreferences.getNameSuffixStyle(),
                        exportFileBaseName = userPreferences.getExportFileBaseName(),
                        labelEnabled = userPreferences.isContactLabelEnabled(),
                        label = userPreferences.getContactLabel(),
                        autoSaveEnabled = rules.enabled,
                        autoSaveMinConfidence = rules.minConfidence,
                        autoSaveDailyLimit = rules.dailyLimit,
                        saved = true,
                    )
                loaded = true
            }
        }

        /**
         * Every change is stored automatically (text after a short pause), so a user who
         * presses Back without tapping "Save" no longer loses their settings.
         */
        private fun update(
            delayMs: Long = 0,
            transform: (NamingSettingsUiState) -> NamingSettingsUiState,
        ) {
            _uiState.value = transform(_uiState.value).copy(saved = false)
            scheduleSave(delayMs)
        }

        private fun scheduleSave(delayMs: Long) {
            if (!loaded) return
            saveJob?.cancel()
            saveJob =
                viewModelScope.launch {
                    if (delayMs > 0) delay(delayMs)
                    persist()
                }
        }

        fun updatePrefix(prefix: String) = update(TYPING_DELAY_MS) { it.copy(prefix = prefix) }

        fun updateSuffixStyle(style: NameSuffixStyle) = update { it.copy(suffixStyle = style) }

        fun updateExportFileBaseName(name: String) = update(TYPING_DELAY_MS) { it.copy(exportFileBaseName = name) }

        fun updateLabelEnabled(enabled: Boolean) = update { it.copy(labelEnabled = enabled) }

        fun updateLabel(label: String) = update(TYPING_DELAY_MS) { it.copy(label = label) }

        fun updateAutoSaveEnabled(enabled: Boolean) = update { it.copy(autoSaveEnabled = enabled) }

        // Sliders update the screen while dragging and are stored once the finger lifts
        // (see [commitSliders]) instead of writing to disk dozens of times per drag.
        fun updateAutoSaveMinConfidence(value: Int) {
            _uiState.value = _uiState.value.copy(autoSaveMinConfidence = value, saved = false)
        }

        fun updateAutoSaveDailyLimit(value: Int) {
            _uiState.value = _uiState.value.copy(autoSaveDailyLimit = value, saved = false)
        }

        fun commitSliders() = scheduleSave(0)

        fun save() {
            if (!loaded) return
            saveJob?.cancel()
            saveJob = viewModelScope.launch { persist() }
        }

        private suspend fun persist() {
            val state = _uiState.value
            userPreferences.setNamePrefix(state.prefix)
            userPreferences.setNameSuffixStyle(state.suffixStyle)
            userPreferences.setExportFileBaseName(state.exportFileBaseName.trim().ifBlank { "smartsave_contacts" })
            userPreferences.setContactLabel(state.labelEnabled, state.label.trim())
            userPreferences.setAutoSaveRules(
                UserPreferences.AutoSaveRules(
                    enabled = state.autoSaveEnabled,
                    minConfidence = state.autoSaveMinConfidence,
                    dailyLimit = state.autoSaveDailyLimit,
                ),
            )
            // Only mark as saved if nothing changed while we were writing.
            if (_uiState.value == state) _uiState.value = state.copy(saved = true)
        }

        private companion object {
            const val TYPING_DELAY_MS = 500L
        }
    }
