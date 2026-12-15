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
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShareCardUiState(
    val name: String = "",
    val number: String = "",
    val saved: Boolean = false,
)

@HiltViewModel
class ShareCardViewModel
    @Inject
    constructor(
        private val userPreferences: UserPreferences,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ShareCardUiState())
        val uiState: StateFlow<ShareCardUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                _uiState.value =
                    ShareCardUiState(
                        name = userPreferences.getOwnName(),
                        number = userPreferences.getOwnNumber(),
                    )
            }
        }

        fun updateName(name: String) {
            _uiState.value = _uiState.value.copy(name = name, saved = false)
        }

        fun updateNumber(number: String) {
            _uiState.value = _uiState.value.copy(number = number, saved = false)
        }

        fun save() {
            viewModelScope.launch {
                userPreferences.setOwnCard(_uiState.value.name, _uiState.value.number)
                _uiState.value = _uiState.value.copy(saved = true)
            }
        }

        /** Returns a shareable VCF string, or null if the number isn't valid yet. */
        suspend fun buildOwnVcf(): String? {
            val region = userPreferences.getDefaultRegion()
            val state = _uiState.value
            val found =
                PhoneNumberExtractor(region)
                    .extract(state.number, CandidateSourceHint.PLAIN_TEXT)
                    .firstOrNull() ?: return null

            val displayName = state.name.ifBlank { "Kontak Saya" }
            return buildString {
                append("BEGIN:VCARD\r\n")
                append("VERSION:3.0\r\n")
                append("N:;").append(displayName).append(";;;\r\n")
                append("FN:").append(displayName).append("\r\n")
                append("TEL;TYPE=CELL:").append(found.e164).append("\r\n")
                append("END:VCARD\r\n")
            }
        }
    }
