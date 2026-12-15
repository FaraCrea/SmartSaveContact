package com.smartsave.contacts.domain.usecase

import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import com.smartsave.contacts.domain.repository.DeviceContactsProvider
import com.smartsave.contacts.domain.tagging.CandidateTagger
import com.smartsave.contacts.numberengine.CandidateSourceHint
import com.smartsave.contacts.numberengine.ContactMatcher
import com.smartsave.contacts.numberengine.ExistingContactRef
import com.smartsave.contacts.numberengine.PhoneNumberExtractor
import com.smartsave.contacts.numberengine.MatchStatus as EngineMatchStatus
import java.util.UUID

/**
 * The Phase 0 pipeline: raw text in -> validated, deduped [ContactCandidate]s
 * staged for user review. Shared by every zero-permission capture path (paste,
 * share-intent, OCR) — they all just supply different [rawText]/[source] and
 * funnel through the same extraction + dedup logic.
 */
class ExtractAndStageCandidatesUseCase(
    private val repository: ContactCandidateRepository,
    private val deviceContactsProvider: DeviceContactsProvider,
    private val defaultRegion: suspend () -> String,
    private val tagger: CandidateTagger = CandidateTagger(),
    /** Called after new candidates are staged (e.g. for rule-based auto-save). */
    private val onStaged: (suspend (List<ContactCandidate>) -> Unit)? = null,
) {
    suspend operator fun invoke(
        rawText: String,
        source: CaptureSource,
        sourceHint: CandidateSourceHint = CandidateSourceHint.PLAIN_TEXT,
        onDiagnostic: ((String) -> Unit)? = null,
    ): List<ContactCandidate> {
        val region = defaultRegion()
        val extractor = PhoneNumberExtractor(region)
        val matcher = ContactMatcher(region)

        val extracted = extractor.extract(rawText, sourceHint, onDiagnostic)
        if (extracted.isEmpty()) return emptyList()

        // Skip numbers already known locally — essential for sources like the
        // chat-list scanner, which re-reads overlapping screens dozens of times
        // per second while scrolling and would otherwise stage the same number
        // as a brand-new row on every single read.
        val alreadyKnown = repository.getAllKnownE164s().toHashSet()
        val newExtracted = extracted.filter { it.e164 !in alreadyKnown }
        onDiagnostic?.invoke("stage: extracted=${extracted.size} alreadyKnown=${alreadyKnown.size} newExtracted=${newExtracted.size}")
        if (newExtracted.isEmpty()) return emptyList()

        val contactIndex =
            matcher.buildIndex(
                deviceContactsProvider.getAllPhoneNumbers().map {
                    ExistingContactRef(it.displayName, it.rawNumber)
                },
            )

        val tag = tagger.classify(rawText)
        val now = System.currentTimeMillis()
        val candidates =
            newExtracted.map { found ->
                val matchResult = matcher.match(found.e164, contactIndex)
                ContactCandidate(
                    id = UUID.randomUUID().toString(),
                    rawText = found.rawText,
                    e164 = found.e164,
                    numberType = found.numberType,
                    suggestedName = null,
                    source = source,
                    confidence = found.confidence,
                    matchStatus = matchResult.status.toDomain(),
                    capturedAt = now,
                    status = CandidateStatus.PENDING,
                    tag = tag,
                )
            }

        repository.upsertAll(candidates)
        onStaged?.invoke(candidates)
        return candidates
    }

    private fun EngineMatchStatus.toDomain(): MatchStatus =
        when (this) {
            EngineMatchStatus.NEW -> MatchStatus.NEW
            EngineMatchStatus.LIKELY_DUPLICATE -> MatchStatus.LIKELY_DUPLICATE
            EngineMatchStatus.EXACT_DUPLICATE -> MatchStatus.EXACT_DUPLICATE
        }
}
