package com.smartsave.contacts.ui.pastetext

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.usecase.ExtractAndStageCandidatesUseCase
import com.smartsave.contacts.ui.common.CaptureFeedback
import com.smartsave.contacts.ui.common.CaptureResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PasteTextViewModel
    @Inject
    constructor(
        private val extractAndStage: ExtractAndStageCandidatesUseCase,
        private val feedback: CaptureFeedback,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<CaptureResult>(CaptureResult.Idle)
        val uiState: StateFlow<CaptureResult> = _uiState.asStateFlow()

        fun extract(text: String) {
            if (text.isBlank() || _uiState.value == CaptureResult.Working) return
            viewModelScope.launch {
                _uiState.value = CaptureResult.Working
                _uiState.value =
                    try {
                        val found = extractAndStage(text, CaptureSource.MANUAL_PASTE)
                        feedback.resultFor(text, found.size)
                    } catch (e: Exception) {
                        CaptureResult.Error(e.message ?: e.javaClass.simpleName)
                    }
            }
        }

        fun resetState() {
            _uiState.value = CaptureResult.Idle
        }
    }
