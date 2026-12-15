package com.smartsave.contacts.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import com.smartsave.contacts.domain.repository.DeviceContactsProvider
import com.smartsave.contacts.domain.tagging.CandidateTag
import com.smartsave.contacts.export.ContactsProviderWriter
import com.smartsave.contacts.export.CsvGenerator
import com.smartsave.contacts.export.VcfGenerator
import com.smartsave.contacts.numberengine.ContactMatcher
import com.smartsave.contacts.numberengine.ExistingContactRef
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.smartsave.contacts.numberengine.MatchStatus as EngineMatchStatus

enum class ReviewSort { NEWEST, CONFIDENCE, TAG }

data class ReviewFilter(
    val query: String = "",
    val hideDuplicates: Boolean = false,
    val tag: CandidateTag? = null,
    val source: CaptureSource? = null,
    val sort: ReviewSort = ReviewSort.NEWEST,
)

data class SaveSummary(
    val saved: Int,
    val skippedDuplicates: Int,
    val failed: Int,
)

@HiltViewModel
class ReviewViewModel
    @Inject
    constructor(
        private val repository: ContactCandidateRepository,
        private val contactsProviderWriter: ContactsProviderWriter,
        private val userPreferences: UserPreferences,
        private val deviceContactsProvider: DeviceContactsProvider,
    ) : ViewModel() {
        private val allPending: StateFlow<List<ContactCandidate>> =
            repository
                .observeByStatus(CandidateStatus.PENDING)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        private val _filter = MutableStateFlow(ReviewFilter())
        val filter: StateFlow<ReviewFilter> = _filter.asStateFlow()

        /** Total pending regardless of filter — for the title count. */
        val totalPending: StateFlow<Int> =
            allPending
                .combine(_filter) { all, _ -> all.size }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

        val pendingCandidates: StateFlow<List<ContactCandidate>> =
            allPending
                .combine(_filter) { all, f -> applyFilter(all, f) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())
        val selectedIds: StateFlow<Set<String>> = _selectedIds.asStateFlow()

        private val _saveSummary = MutableStateFlow<SaveSummary?>(null)
        val saveSummary: StateFlow<SaveSummary?> = _saveSummary.asStateFlow()

        private val _undoDismissIds = MutableStateFlow<Set<String>>(emptySet())
        val undoDismissIds: StateFlow<Set<String>> = _undoDismissIds.asStateFlow()

        fun updateFilter(transform: (ReviewFilter) -> ReviewFilter) {
            _filter.value = transform(_filter.value)
        }

        private fun applyFilter(
            all: List<ContactCandidate>,
            f: ReviewFilter,
        ): List<ContactCandidate> {
            val q = f.query.trim().lowercase()
            val digitsQuery = q.filter { it.isDigit() }
            val filtered =
                all.filter { c ->
                    (!f.hideDuplicates || c.matchStatus == MatchStatus.NEW) &&
                        (f.tag == null || c.tag == f.tag) &&
                        (f.source == null || c.source == f.source) &&
                        (
                            q.isEmpty() ||
                                (c.suggestedName?.lowercase()?.contains(q) == true) ||
                                (digitsQuery.isNotEmpty() && c.e164.contains(digitsQuery))
                        )
                }
            return when (f.sort) {
                ReviewSort.NEWEST -> filtered
                ReviewSort.CONFIDENCE -> filtered.sortedByDescending { it.confidence }
                ReviewSort.TAG -> filtered.sortedBy { it.tag.ordinal }
            }
        }

        fun toggleSelected(id: String) {
            _selectedIds.value =
                if (id in _selectedIds.value) {
                    _selectedIds.value - id
                } else {
                    _selectedIds.value + id
                }
        }

        /** Selects everything currently visible (i.e. after filters), not hidden rows. */
        fun selectAll() {
            _selectedIds.value = pendingCandidates.value.map { it.id }.toSet()
        }

        fun clearSelection() {
            _selectedIds.value = emptySet()
        }

        private fun selectedCandidates(): List<ContactCandidate> = allPending.value.filter { it.id in _selectedIds.value }

        private suspend fun activeLabel(): String? =
            if (userPreferences.isContactLabelEnabled()) userPreferences.getContactLabel() else null

        fun rename(
            id: String,
            name: String,
        ) {
            viewModelScope.launch { repository.updateName(id, name.trim().ifBlank { null }) }
        }

        fun saveSelectedDirectlyToContacts() {
            val selected = selectedCandidates()
            if (selected.isEmpty()) return
            viewModelScope.launch {
                val prefix = userPreferences.getNamePrefix()
                val style = userPreferences.getNameSuffixStyle()

                // Re-check against the device contacts right now: the user may have
                // saved some of these numbers by hand since they were captured.
                val matcher = ContactMatcher(userPreferences.getDefaultRegion())
                val index =
                    matcher.buildIndex(
                        deviceContactsProvider.getAllPhoneNumbers().map { ExistingContactRef(it.displayName, it.rawNumber) },
                    )
                val (dupes, toSave) =
                    selected.partition { matcher.match(it.e164, index).status == EngineMatchStatus.EXACT_DUPLICATE }

                val saved = if (toSave.isEmpty()) emptyList() else contactsProviderWriter.saveDirectly(toSave, prefix, style, activeLabel())
                val doneIds = saved.map { it.id }.toSet() + dupes.map { it.id }.toSet()
                repository.updateStatuses(doneIds, CandidateStatus.SAVED)

                // Only deselect what actually saved — anything that failed (e.g. one
                // chunk hit TransactionTooLargeException) stays selected and PENDING
                // so the user can see it didn't go through and retry, instead of it
                // silently vanishing from the list.
                _selectedIds.value = _selectedIds.value - doneIds
                _saveSummary.value = SaveSummary(saved.size, dupes.size, toSave.size - saved.size)
            }
        }

        fun dismissSelected() {
            val ids = _selectedIds.value
            if (ids.isEmpty()) return
            viewModelScope.launch {
                repository.updateStatuses(ids, CandidateStatus.DISMISSED)
                _undoDismissIds.value = ids
                _selectedIds.value = emptySet()
            }
        }

        /** Dismisses every pending exact duplicate in one tap. */
        fun dismissExactDuplicates() {
            val ids = allPending.value.filter { it.matchStatus == MatchStatus.EXACT_DUPLICATE }.map { it.id }.toSet()
            if (ids.isEmpty()) return
            viewModelScope.launch {
                repository.updateStatuses(ids, CandidateStatus.DISMISSED)
                _undoDismissIds.value = ids
                _selectedIds.value = _selectedIds.value - ids
            }
        }

        fun undoDismiss() {
            val ids = _undoDismissIds.value
            if (ids.isEmpty()) return
            viewModelScope.launch {
                repository.updateStatuses(ids, CandidateStatus.PENDING)
                _undoDismissIds.value = emptySet()
            }
        }

        fun consumeUndo() {
            _undoDismissIds.value = emptySet()
        }

        suspend fun buildVcfForSelected(): String {
            val prefix = userPreferences.getNamePrefix()
            val style = userPreferences.getNameSuffixStyle()
            return VcfGenerator.generate(selectedCandidates(), prefix, style, activeLabel())
        }

        suspend fun buildCsvForSelected(): String {
            val prefix = userPreferences.getNamePrefix()
            val style = userPreferences.getNameSuffixStyle()
            return CsvGenerator.generate(selectedCandidates(), prefix, style)
        }

        suspend fun getExportFileBaseName(): String = userPreferences.getExportFileBaseName()

        fun markExported(ids: Set<String>) {
            viewModelScope.launch {
                repository.updateStatuses(ids, CandidateStatus.EXPORTED)
                _selectedIds.value = emptySet()
            }
        }

        fun consumeSaveSummary() {
            _saveSummary.value = null
        }

        /**
         * Wipes every locally staged candidate (any status) so the scanner
         * treats every number as new again on the next capture pass. Doesn't
         * touch contacts already saved for real in Android's Contacts Provider.
         */
        fun resetAllCaptured() {
            viewModelScope.launch {
                repository.deleteAll()
                _selectedIds.value = emptySet()
            }
        }
    }
