package com.smartsave.contacts.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ContactCandidateEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contactCandidateDao(): ContactCandidateDao
}
