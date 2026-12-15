package com.smartsave.contacts.ui.namingsettings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.naming.NameSuffixStyle
import dagger.hilt.android.lifecycle.HiltViewModel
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
                    )
            }
        }

        private fun update(transform: (NamingSettingsUiState) -> NamingSettingsUiState) {
            _uiState.value = transform(_uiState.value).copy(saved = false)
        }

        fun updatePrefix(prefix: String) = update { it.copy(prefix = prefix) }

        fun updateSuffixStyle(style: NameSuffixStyle) = update { it.copy(suffixStyle = style) }

        fun updateExportFileBaseName(name: String) = update { it.copy(exportFileBaseName = name) }

        fun updateLabelEnabled(enabled: Boolean) = update { it.copy(labelEnabled = enabled) }

        fun updateLabel(label: String) = update { it.copy(label = label) }

        fun updateAutoSaveEnabled(enabled: Boolean) = update { it.copy(autoSaveEnabled = enabled) }

        fun updateAutoSaveMinConfidence(value: Int) = update { it.copy(autoSaveMinConfidence = value) }

        fun updateAutoSaveDailyLimit(value: Int) = update { it.copy(autoSaveDailyLimit = value) }

        fun save() {
            val state = _uiState.value
            viewModelScope.launch {
                userPreferences.setNamePrefix(state.prefix)
                userPreferences.setNameSuffixStyle(state.suffixStyle)
                userPreferences.setExportFileBaseName(state.exportFileBaseName.ifBlank { "smartsave_contacts" })
                userPreferences.setContactLabel(state.labelEnabled, state.label.trim())
                userPreferences.setAutoSaveRules(
                    UserPreferences.AutoSaveRules(
                        enabled = state.autoSaveEnabled,
                        minConfidence = state.autoSaveMinConfidence,
                        dailyLimit = state.autoSaveDailyLimit,
                    ),
                )
                _uiState.value = state.copy(saved = true)
            }
        }
    }
