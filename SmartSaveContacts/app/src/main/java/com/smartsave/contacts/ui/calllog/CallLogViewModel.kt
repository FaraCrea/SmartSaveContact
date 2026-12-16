package com.smartsave.contacts.ui.calllog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.repository.CallLogProvider
import com.smartsave.contacts.domain.usecase.ExtractAndStageCandidatesUseCase
import com.smartsave.contacts.numberengine.CandidateSourceHint
import com.smartsave.contacts.ui.common.CaptureFeedback
import com.smartsave.contacts.ui.common.CaptureResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CallLogViewModel
    @Inject
    constructor(
        private val callLogProvider: CallLogProvider,
        private val extractAndStage: ExtractAndStageCandidatesUseCase,
        private val feedback: CaptureFeedback,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<CaptureResult>(CaptureResult.Idle)
        val uiState: StateFlow<CaptureResult> = _uiState.asStateFlow()

        /** Time-boxed, single scan triggered by the user — never runs in the background. */
        fun scanNow() {
            if (_uiState.value == CaptureResult.Working) return
            viewModelScope.launch {
                _uiState.value = CaptureResult.Working
                _uiState.value =
                    try {
                        val entries = callLogProvider.getRecentCalls(limit = 100)
                        val joinedNumbers = entries.joinToString(separator = "\n") { it.rawNumber }
                        val found = extractAndStage(joinedNumbers, CaptureSource.CALL_LOG, CandidateSourceHint.CALL_LOG)
                        // Before, an empty scan still jumped to an empty Review screen.
                        feedback.resultFor(joinedNumbers, found.size, CandidateSourceHint.CALL_LOG)
                    } catch (e: SecurityException) {
                        CaptureResult.PermissionDenied
                    } catch (e: Exception) {
                        CaptureResult.Error(e.message ?: e.javaClass.simpleName)
                    }
            }
        }

        fun permissionDenied() {
            _uiState.value = CaptureResult.PermissionDenied
        }

        fun resetState() {
            _uiState.value = CaptureResult.Idle
        }
    }
