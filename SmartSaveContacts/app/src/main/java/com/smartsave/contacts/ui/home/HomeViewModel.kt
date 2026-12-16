package com.smartsave.contacts.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import com.smartsave.contacts.update.UpdateChecker
import com.smartsave.contacts.update.UpdateInfo
import com.smartsave.contacts.update.UpdateState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

/** The few numbers the home dashboard shows, computed in one pass over one query. */
data class HomeSummary(
    val pending: Int = 0,
    val saved: Int = 0,
    val today: Int = 0,
    val total: Int = 0,
)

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

        // One Room query feeds the whole dashboard; it only re-emits when the table
        // changes and stops 5 s after the screen leaves, so idle cost is zero.
        val summary: StateFlow<HomeSummary> =
            repository
                .observeAll()
                .map { all ->
                    val todayStart = startOfToday()
                    var pending = 0
                    var saved = 0
                    var today = 0
                    for (c in all) {
                        when (c.status) {
                            CandidateStatus.PENDING -> pending++
                            CandidateStatus.SAVED, CandidateStatus.EXPORTED -> saved++
                            CandidateStatus.DISMISSED -> Unit
                        }
                        if (c.capturedAt >= todayStart) today++
                    }
                    HomeSummary(pending = pending, saved = saved, today = today, total = all.size)
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeSummary())

        /** Kept for callers that only need the pending number. */
        val pendingCount: StateFlow<Int> =
            summary.map { it.pending }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

        private fun startOfToday(): Long =
            Calendar
                .getInstance()
                .apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
    }
