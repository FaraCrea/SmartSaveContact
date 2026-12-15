package com.smartsave.contacts.export

import android.content.ContentProviderOperation
import android.content.Context
import android.provider.ContactsContract
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.naming.ContactNamer
import com.smartsave.contacts.domain.naming.NameSuffixStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Saves candidates straight into the device's Contacts app in one batch
 * operation — no "export a file, then import it" round trip like competing
 * apps require. Needs android.permission.WRITE_CONTACTS.
 */
class ContactsProviderWriter(
    private val context: Context,
) {
    /**
     * Saves in chunks of [BATCH_SIZE], not one giant [ContentProviderOperation]
     * batch — a single applyBatch() call is a Binder transaction with a ~1MB
     * size ceiling, and this app's whole point is saving hundreds of contacts
     * at once, which can exceed it (TransactionTooLargeException). Each chunk
     * is also wrapped individually so one bad chunk (or a mid-batch permission
     * revoke) doesn't crash the app or discard progress already made by
     * earlier chunks.
     *
     * Returns the subset of [candidates] that were actually written — NOT a
     * count. Callers must only mark THESE as saved; assuming "all requested
     * == all saved" when a chunk can legitimately fail would silently mark
     * un-saved candidates as done, losing them from the pending list without
     * them ever reaching the Contacts app.
     */
    suspend fun saveDirectly(
        candidates: List<ContactCandidate>,
        namePrefix: String = "Lead-",
        suffixStyle: NameSuffixStyle = NameSuffixStyle.LAST_DIGITS,
        groupLabel: String? = null,
    ): List<ContactCandidate> =
        withContext(Dispatchers.IO) {
            val saved = mutableListOf<ContactCandidate>()
            // Best effort: a failure here must never block the contacts themselves
            // from being saved, so a missing label just means "saved without label".
            val groupId = groupLabel?.let { runCatching { ensureGroup(it) }.getOrNull() }
            var startIndex = 0
            for (chunk in candidates.chunked(BATCH_SIZE)) {
                val ops = buildOps(chunk, startIndex, candidates.size, namePrefix, suffixStyle, groupId)
                try {
                    context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                    saved += chunk
                } catch (e: Exception) {
                    // Swallow and move on to the next chunk — partial success beats a
                    // full crash when the app's core use case is bulk-saving.
                }
                startIndex += chunk.size
            }
            saved
        }

    private fun buildOps(
        chunk: List<ContactCandidate>,
        startIndex: Int,
        totalInBatch: Int,
        namePrefix: String,
        suffixStyle: NameSuffixStyle,
        groupId: Long?,
    ): ArrayList<ContentProviderOperation> {
        val ops = ArrayList<ContentProviderOperation>()
        chunk.forEachIndexed { offset, candidate ->
            val name =
                ContactNamer.buildName(
                    prefix = namePrefix,
                    style = suffixStyle,
                    indexInBatch = startIndex + offset,
                    totalInBatch = totalInBatch,
                    e164 = candidate.e164,
                    suggestedName = candidate.suggestedName,
                )
            val rawContactInsertIndex = ops.size

            ops +=
                ContentProviderOperation
                    .newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null as String?)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null as String?)
                    .build()

            ops +=
                ContentProviderOperation
                    .newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactInsertIndex)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                    ).withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
                    .build()

            ops +=
                ContentProviderOperation
                    .newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactInsertIndex)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                    ).withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, candidate.e164)
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
                    ).build()

            if (groupId != null) {
                ops +=
                    ContentProviderOperation
                        .newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactInsertIndex)
                        .withValue(
                            ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE,
                        ).withValue(ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID, groupId)
                        .build()
            }
        }
        return ops
    }

    /** Finds the local contact group titled [title], creating it if needed. */
    private fun ensureGroup(title: String): Long? {
        val resolver = context.contentResolver
        resolver
            .query(
                ContactsContract.Groups.CONTENT_URI,
                arrayOf(ContactsContract.Groups._ID),
                "${ContactsContract.Groups.TITLE} = ? AND ${ContactsContract.Groups.DELETED} = 0",
                arrayOf(title),
                null,
            )?.use { if (it.moveToFirst()) return it.getLong(0) }

        val values =
            android.content.ContentValues().apply {
                put(ContactsContract.Groups.TITLE, title)
                put(ContactsContract.Groups.GROUP_VISIBLE, 1)
                putNull(ContactsContract.Groups.ACCOUNT_NAME)
                putNull(ContactsContract.Groups.ACCOUNT_TYPE)
            }
        val uri = resolver.insert(ContactsContract.Groups.CONTENT_URI, values) ?: return null
        return android.content.ContentUris.parseId(uri)
    }

    private companion object {
        const val BATCH_SIZE = 50
    }
}
