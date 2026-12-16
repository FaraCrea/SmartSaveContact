package com.smartsave.contacts.ui.sheetssync

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.R
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import com.smartsave.contacts.sync.SheetsApiClient
import com.smartsave.contacts.sync.SheetsAuthManager
import com.smartsave.contacts.sync.SheetsAuthResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SheetsSyncUiState {
    data object Idle : SheetsSyncUiState

    data object Authorizing : SheetsSyncUiState

    data class NeedsConsent(
        val intentSender: android.content.IntentSender,
    ) : SheetsSyncUiState

    data object Syncing : SheetsSyncUiState

    data class Done(
        val syncedCount: Int,
        val failedCount: Int,
    ) : SheetsSyncUiState

    data class Error(
        val message: String,
    ) : SheetsSyncUiState
}

@HiltViewModel
class SheetsSyncViewModel
    @Inject
    constructor(
        private val authManager: SheetsAuthManager,
        private val apiClient: SheetsApiClient,
        private val repository: ContactCandidateRepository,
        private val userPreferences: UserPreferences,
        @ApplicationContext private val context: Context,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<SheetsSyncUiState>(SheetsSyncUiState.Idle)
        val uiState: StateFlow<SheetsSyncUiState> = _uiState.asStateFlow()

        private val _spreadsheetId = MutableStateFlow("")
        val spreadsheetId: StateFlow<String> = _spreadsheetId.asStateFlow()

        init {
            viewModelScope.launch {
                _spreadsheetId.value = userPreferences.getSheetsSpreadsheetId()
            }
        }

        fun updateSpreadsheetId(id: String) {
            _spreadsheetId.value = id
            viewModelScope.launch { userPreferences.setSheetsSpreadsheetId(id) }
        }

        /** Number of PENDING candidates, so the screen can say what a sync will send. */
        val pendingCount: StateFlow<Int> =
            repository
                .observeByStatus(CandidateStatus.PENDING)
                .map { it.size }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

        fun syncPendingCandidates() {
            // Check the ID first: no point asking for Google consent without one.
            if (normalizedSheetId().isBlank()) {
                _uiState.value = SheetsSyncUiState.Error(context.getString(R.string.sheets_error_spreadsheet_id_required))
                return
            }
            viewModelScope.launch {
                _uiState.value = SheetsSyncUiState.Authorizing
                when (val authResult = authManager.requestAuthorization()) {
                    is SheetsAuthResult.Authorized -> pushAll(authResult.accessToken)
                    is SheetsAuthResult.NeedsConsent -> {
                        _uiState.value = SheetsSyncUiState.NeedsConsent(authResult.intentSender)
                    }
                    is SheetsAuthResult.Failed -> {
                        _uiState.value = SheetsSyncUiState.Error(authResult.message)
                    }
                }
            }
        }

        /** Called by the screen after the consent activity result comes back. */
        fun onConsentResult(data: Intent?) {
            when (val result = authManager.handleConsentResult(data)) {
                is SheetsAuthResult.Authorized -> viewModelScope.launch { pushAll(result.accessToken) }
                is SheetsAuthResult.Failed -> _uiState.value = SheetsSyncUiState.Error(result.message)
                is SheetsAuthResult.NeedsConsent -> {
                    _uiState.value = SheetsSyncUiState.Error(context.getString(R.string.sheets_error_consent_incomplete))
                }
            }
        }

        private suspend fun pushAll(accessToken: String) {
            _uiState.value = SheetsSyncUiState.Syncing
            val sheetId = normalizedSheetId()
            if (sheetId.isBlank()) {
                _uiState.value = SheetsSyncUiState.Error(context.getString(R.string.sheets_error_spreadsheet_id_required))
                return
            }

            val pending = repository.observeByStatus(CandidateStatus.PENDING).first()
            var synced = 0
            var failed = 0
            // One request per chunk, not per contact: hundreds of pending numbers
            // would otherwise mean hundreds of sequential HTTP round trips.
            for (chunk in pending.chunked(SYNC_CHUNK_SIZE)) {
                val rows =
                    chunk.map { candidate ->
                        listOf(
                            candidate.suggestedName ?: "",
                            candidate.e164,
                            candidate.source.name,
                            candidate.tag.name,
                            candidate.confidence.toString(),
                        )
                    }
                if (apiClient.appendRows(accessToken, sheetId, rows = rows).isSuccess) {
                    // Mark as sent so the next sync doesn't append the same rows again.
                    repository.updateStatuses(chunk.map { it.id }, CandidateStatus.EXPORTED)
                    synced += chunk.size
                } else {
                    failed += chunk.size
                }
            }
            _uiState.value = SheetsSyncUiState.Done(synced, failed)
        }

        /**
         * Accepts either the bare ID or a full link such as
         * https://docs.google.com/spreadsheets/d/<id>/edit, which is what most users copy.
         */
        private fun normalizedSheetId(): String {
            val raw = _spreadsheetId.value.trim()
            val match = Regex("/spreadsheets/d/([a-zA-Z0-9-_]+)").find(raw)
            return match?.groupValues?.get(1) ?: raw
        }

        fun resetState() {
            _uiState.value = SheetsSyncUiState.Idle
        }
    
        private companion object {
            const val SYNC_CHUNK_SIZE = 200
        }
    }
