package com.smartsave.contacts.ui.sharecard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.numberengine.CandidateSourceHint
import com.smartsave.contacts.numberengine.PhoneNumberExtractor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShareCardUiState(
    val name: String = "",
    val number: String = "",
    val saved: Boolean = false,
    /** Set when the user tried to share or show the QR with a number that isn't valid. */
    val invalidNumber: Boolean = false,
    /** Formatted number as it will appear on the card (E.164), once valid. */
    val previewNumber: String? = null,
)

@HiltViewModel
class ShareCardViewModel
    @Inject
    constructor(
        private val userPreferences: UserPreferences,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ShareCardUiState())
        val uiState: StateFlow<ShareCardUiState> = _uiState.asStateFlow()

        private var userEdited = false

        init {
            viewModelScope.launch {
                val name = userPreferences.getOwnName()
                val number = userPreferences.getOwnNumber()
                // Don't overwrite what the user already typed while prefs were loading.
                if (!userEdited) {
                    _uiState.update { it.copy(name = name, number = number, saved = name.isNotBlank() || number.isNotBlank()) }
                    refreshPreview()
                }
            }
        }

        fun updateName(name: String) {
            userEdited = true
            _uiState.update { it.copy(name = name, saved = false) }
        }

        fun updateNumber(number: String) {
            userEdited = true
            _uiState.update { it.copy(number = number, saved = false, invalidNumber = false) }
            viewModelScope.launch { refreshPreview() }
        }

        fun save() {
            viewModelScope.launch { persist() }
        }

        private suspend fun persist() {
            val state = _uiState.value
            userPreferences.setOwnCard(state.name.trim(), state.number.trim())
            _uiState.update { it.copy(saved = true) }
        }

        private suspend fun refreshPreview() {
            val number = _uiState.value.number
            val e164 =
                if (number.isBlank()) {
                    null
                } else {
                    PhoneNumberExtractor(userPreferences.getDefaultRegion())
                        .extract(number, CandidateSourceHint.PLAIN_TEXT)
                        .firstOrNull()
                        ?.e164
                }
            if (_uiState.value.number == number) _uiState.update { it.copy(previewNumber = e164) }
        }

        /**
         * Returns a shareable VCF string, or null if the number isn't valid yet (and flags
         * [ShareCardUiState.invalidNumber] so the screen can explain why nothing happened).
         * Sharing also saves the card, so the user never loses what they typed.
         */
        suspend fun buildOwnVcf(defaultName: String): String? {
            val region = userPreferences.getDefaultRegion()
            val state = _uiState.value
            val found =
                PhoneNumberExtractor(region)
                    .extract(state.number, CandidateSourceHint.PLAIN_TEXT)
                    .firstOrNull()
            if (found == null) {
                _uiState.update { it.copy(invalidNumber = true) }
                return null
            }
            if (!state.saved) persist()

            val displayName = escapeVCard(state.name.trim().ifBlank { defaultName })
            return buildString {
                append("BEGIN:VCARD\r\n")
                append("VERSION:3.0\r\n")
                append("N:;").append(displayName).append(";;;\r\n")
                append("FN:").append(displayName).append("\r\n")
                append("TEL;TYPE=CELL:").append(found.e164).append("\r\n")
                append("END:VCARD\r\n")
            }
        }

        /** vCard 3.0 text escaping (RFC 2426): backslash, comma, semicolon and newlines. */
        private fun escapeVCard(value: String): String =
            value
                .replace("\\", "\\\\")
                .replace(",", "\\,")
                .replace(";", "\\;")
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
    }
