package com.smartsave.contacts.data.local

import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.domain.tagging.CandidateTag
import com.smartsave.contacts.numberengine.PhoneNumberType

fun ContactCandidate.toEntity() =
    ContactCandidateEntity(
        id = id,
        rawText = rawText,
        e164 = e164,
        numberType = numberType.name,
        suggestedName = suggestedName,
        source = source.name,
        confidence = confidence,
        matchStatus = matchStatus.name,
        capturedAt = capturedAt,
        status = status.name,
        tag = tag.name,
    )

fun ContactCandidateEntity.toDomain() =
    ContactCandidate(
        id = id,
        rawText = rawText,
        e164 = e164,
        numberType = PhoneNumberType.valueOf(numberType),
        suggestedName = suggestedName,
        source = CaptureSource.valueOf(source),
        confidence = confidence,
        matchStatus = MatchStatus.valueOf(matchStatus),
        capturedAt = capturedAt,
        status = CandidateStatus.valueOf(status),
        tag = CandidateTag.valueOf(tag),
    )
