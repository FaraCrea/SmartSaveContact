package com.smartsave.contacts.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Everything that has left the Review list: saved, exported or dismissed numbers.
 * Gives the app the "read / update / delete" it was missing for handled numbers:
 * a handled number can be put back into Review or removed from the local list.
 */
@HiltViewModel
class HistoryViewModel
    @Inject
    constructor(
        private val repository: ContactCandidateRepository,
    ) : ViewModel() {
        private val handled: StateFlow<List<ContactCandidate>> =
            repository
                .observeAll()
                .map { all -> all.filter { it.status != CandidateStatus.PENDING } }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        private val _status = MutableStateFlow<CandidateStatus?>(null)
        val status: StateFlow<CandidateStatus?> = _status.asStateFlow()

        private val _query = MutableStateFlow("")
        val query: StateFlow<String> = _query.asStateFlow()

        val total: StateFlow<Int> =
            handled.map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

        val items: StateFlow<List<ContactCandidate>> =
            combine(handled, _status, _query) { list, s, q ->
                val text = q.trim().lowercase()
                val digits = text.filter { it.isDigit() }.trimStart('0')
                list.filter { c ->
                    (s == null || c.status == s) &&
                        (
                            text.isEmpty() ||
                                c.suggestedName?.lowercase()?.contains(text) == true ||
                                (digits.length >= 3 && c.e164.contains(digits))
                        )
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        fun setStatus(status: CandidateStatus?) {
            _status.value = status
        }

        fun setQuery(q: String) {
            _query.value = q
        }

        fun restore(id: String) {
            viewModelScope.launch { repository.updateStatus(id, CandidateStatus.PENDING) }
        }

        fun delete(id: String) {
            viewModelScope.launch { repository.delete(id) }
        }
    }
