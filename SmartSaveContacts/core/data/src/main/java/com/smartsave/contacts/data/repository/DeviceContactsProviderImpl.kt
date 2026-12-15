package com.smartsave.contacts.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.smartsave.contacts.domain.repository.DeviceContact
import com.smartsave.contacts.domain.repository.DeviceContactsProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Reads phone numbers already saved on-device, used purely for dedup matching
 * (see ContactMatcher). READ_CONTACTS is a normal (not restricted) permission,
 * but it's still opt-in per the Phase 0 "zero-permission core" design: when it
 * hasn't been granted yet, dedup is simply skipped (every candidate reads as
 * NEW) instead of crashing — matching phones must never block the base
 * extract/export flow.
 */
class DeviceContactsProviderImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : DeviceContactsProvider {
        override suspend fun getAllPhoneNumbers(): List<DeviceContact> =
            withContext(Dispatchers.IO) {
                val hasPermission =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                        PackageManager.PERMISSION_GRANTED
                if (!hasPermission) return@withContext emptyList()

                val results = mutableListOf<DeviceContact>()
                val projection =
                    arrayOf(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                    )
                context.contentResolver
                    .query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        projection,
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        while (cursor.moveToNext()) {
                            val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                            val number = if (numberIdx >= 0) cursor.getString(numberIdx) else null
                            if (!number.isNullOrBlank()) {
                                results += DeviceContact(name ?: "", number)
                            }
                        }
                    }
                results
            }
    }
