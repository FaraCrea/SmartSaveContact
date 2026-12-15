package com.smartsave.contacts.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import com.smartsave.contacts.update.UpdateChecker
import com.smartsave.contacts.update.UpdateInfo
import com.smartsave.contacts.update.UpdateState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        repository: ContactCandidateRepository,
        private val updateChecker: UpdateChecker,
    ) : ViewModel() {
        val updateState: StateFlow<UpdateState> = updateChecker.state

        init {
            // Throttled to once per 6 hours and silent when already up to date or offline.
            viewModelScope.launch { updateChecker.checkIfDue() }
        }

        fun installUpdate(info: UpdateInfo) {
            viewModelScope.launch { updateChecker.downloadAndInstall(info) }
        }

        fun retryInstall() = updateChecker.retryInstall()

        fun dismissUpdate() = updateChecker.dismiss()

        val pendingCount: StateFlow<Int> =
            repository
                .observeByStatus(CandidateStatus.PENDING)
                .map { it.size }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    }
