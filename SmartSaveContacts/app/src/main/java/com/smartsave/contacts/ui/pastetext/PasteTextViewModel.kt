package com.smartsave.contacts.ui.pastetext

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.usecase.ExtractAndStageCandidatesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PasteTextUiState {
    data object Idle : PasteTextUiState

    data object Loading : PasteTextUiState

    data class Success(
        val foundCount: Int,
    ) : PasteTextUiState

    data object NoneFound : PasteTextUiState
}

@HiltViewModel
class PasteTextViewModel
    @Inject
    constructor(
        private val extractAndStage: ExtractAndStageCandidatesUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<PasteTextUiState>(PasteTextUiState.Idle)
        val uiState: StateFlow<PasteTextUiState> = _uiState.asStateFlow()

        fun extract(text: String) {
            if (text.isBlank()) return
            viewModelScope.launch {
                _uiState.value = PasteTextUiState.Loading
                val found = extractAndStage(text, CaptureSource.MANUAL_PASTE)
                _uiState.value =
                    if (found.isEmpty()) {
                        PasteTextUiState.NoneFound
                    } else {
                        PasteTextUiState.Success(found.size)
                    }
            }
        }

        fun resetState() {
            _uiState.value = PasteTextUiState.Idle
        }
    }
