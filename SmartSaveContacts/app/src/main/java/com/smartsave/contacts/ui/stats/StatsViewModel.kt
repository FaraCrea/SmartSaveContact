package com.smartsave.contacts.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.domain.model.CaptureStats
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class StatsViewModel
    @Inject
    constructor(
        repository: ContactCandidateRepository,
    ) : ViewModel() {
        val stats: StateFlow<CaptureStats> =
            repository
                .observeAll()
                .map { CaptureStats.from(it, todayStartMillis()) }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(5000),
                    CaptureStats.from(emptyList(), todayStartMillis()),
                )

        private fun todayStartMillis(): Long =
            LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
