package com.smartsave.contacts.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import androidx.core.content.ContextCompat
import com.smartsave.contacts.domain.repository.CallLogEntry
import com.smartsave.contacts.domain.repository.CallLogProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class CallLogProviderImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : CallLogProvider {
        override suspend fun getRecentCalls(limit: Int): List<CallLogEntry> =
            withContext(Dispatchers.IO) {
                val hasPermission =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
                        PackageManager.PERMISSION_GRANTED
                if (!hasPermission) return@withContext emptyList()

                val results = mutableListOf<CallLogEntry>()
                val projection =
                    arrayOf(
                        CallLog.Calls.NUMBER,
                        CallLog.Calls.CACHED_NAME,
                        CallLog.Calls.DATE,
                    )
                // Note: some ContentProvider implementations reject a LIMIT clause inside
                // sortOrder (validated as plain SQL), so the cap is enforced here instead.
                context.contentResolver
                    .query(
                        CallLog.Calls.CONTENT_URI,
                        projection,
                        null,
                        null,
                        "${CallLog.Calls.DATE} DESC",
                    )?.use { cursor ->
                        val numberIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                        val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                        val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                        while (cursor.moveToNext() && results.size < limit) {
                            val number = if (numberIdx >= 0) cursor.getString(numberIdx) else null
                            if (number.isNullOrBlank()) continue
                            results +=
                                CallLogEntry(
                                    rawNumber = number,
                                    cachedDisplayName = if (nameIdx >= 0) cursor.getString(nameIdx) else null,
                                    timestamp = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L,
                                )
                        }
                    }
                results
            }
    }
