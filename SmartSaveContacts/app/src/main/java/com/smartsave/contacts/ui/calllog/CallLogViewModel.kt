package com.smartsave.contacts.ui.calllog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.repository.CallLogProvider
import com.smartsave.contacts.domain.usecase.ExtractAndStageCandidatesUseCase
import com.smartsave.contacts.numberengine.CandidateSourceHint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CallLogUiState {
    data object Idle : CallLogUiState

    data object Scanning : CallLogUiState

    data class Done(
        val foundCount: Int,
    ) : CallLogUiState
}

@HiltViewModel
class CallLogViewModel
    @Inject
    constructor(
        private val callLogProvider: CallLogProvider,
        private val extractAndStage: ExtractAndStageCandidatesUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<CallLogUiState>(CallLogUiState.Idle)
        val uiState: StateFlow<CallLogUiState> = _uiState.asStateFlow()

        /** Time-boxed, single scan triggered by the user — never runs in the background. */
        fun scanNow() {
            viewModelScope.launch {
                _uiState.value = CallLogUiState.Scanning
                val entries = callLogProvider.getRecentCalls(limit = 100)
                val joinedNumbers = entries.joinToString(separator = "\n") { it.rawNumber }
                val found = extractAndStage(joinedNumbers, CaptureSource.CALL_LOG, CandidateSourceHint.CALL_LOG)
                _uiState.value = CallLogUiState.Done(found.size)
            }
        }

        fun resetState() {
            _uiState.value = CallLogUiState.Idle
        }
    }
