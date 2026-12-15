package com.smartsave.contacts.export

import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.domain.tagging.CandidateTag
import com.smartsave.contacts.numberengine.PhoneNumberType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lossless JSON backup of the captured-number list, so a phone change or a
 * data wipe does not lose it. Restoring is a merge: numbers already present
 * are left untouched (the database has a unique index on e164).
 */
object BackupCodec {
    private const val FORMAT = "smartsave-backup"
    private const val VERSION = 1

    fun encode(candidates: List<ContactCandidate>): String {
        val items = JSONArray()
        candidates.forEach { c ->
            items.put(
                JSONObject()
                    .put("id", c.id)
                    .put("rawText", c.rawText)
                    .put("e164", c.e164)
                    .put("numberType", c.numberType.name)
                    .put("suggestedName", c.suggestedName ?: JSONObject.NULL)
                    .put("source", c.source.name)
                    .put("confidence", c.confidence)
                    .put("matchStatus", c.matchStatus.name)
                    .put("capturedAt", c.capturedAt)
                    .put("status", c.status.name)
                    .put("tag", c.tag.name),
            )
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("count", candidates.size)
            .put("items", items)
            .toString(2)
    }

    /** Returns null when [json] is not a SmartSave backup at all. Unknown enum
     * values (e.g. from a newer app version) fall back to safe defaults rather
     * than failing the whole restore. */
    fun decode(json: String): List<ContactCandidate>? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        if (root.optString("format") != FORMAT) return null
        val items = root.optJSONArray("items") ?: return null

        val result = ArrayList<ContactCandidate>(items.length())
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val e164 = o.optString("e164")
            val id = o.optString("id")
            if (e164.isBlank() || id.isBlank()) continue
            result +=
                ContactCandidate(
                    id = id,
                    rawText = o.optString("rawText", e164),
                    e164 = e164,
                    numberType = enumOrDefault(o.optString("numberType"), PhoneNumberType.UNKNOWN),
                    suggestedName = if (o.isNull("suggestedName")) null else o.optString("suggestedName").ifBlank { null },
                    source = enumOrDefault(o.optString("source"), CaptureSource.MANUAL_PASTE),
                    confidence = o.optInt("confidence", 0),
                    matchStatus = enumOrDefault(o.optString("matchStatus"), MatchStatus.NEW),
                    capturedAt = o.optLong("capturedAt", 0L),
                    status = enumOrDefault(o.optString("status"), CandidateStatus.PENDING),
                    tag = enumOrDefault(o.optString("tag"), CandidateTag.UNKNOWN),
                )
        }
        return result
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(
        name: String,
        default: T,
    ): T = enumValues<T>().firstOrNull { it.name == name } ?: default
}
