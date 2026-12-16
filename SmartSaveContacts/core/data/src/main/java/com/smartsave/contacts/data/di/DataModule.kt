package com.smartsave.contacts.data.di

import android.content.Context
import androidx.room.Room
import com.smartsave.contacts.data.local.AppDatabase
import com.smartsave.contacts.data.local.ContactCandidateDao
import com.smartsave.contacts.data.repository.CallLogProviderImpl
import com.smartsave.contacts.data.repository.ContactCandidateRepositoryImpl
import com.smartsave.contacts.data.repository.DeviceContactsProviderImpl
import com.smartsave.contacts.domain.repository.CallLogProvider
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import com.smartsave.contacts.domain.repository.DeviceContactsProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context,
    ): AppDatabase =
        Room
            .databaseBuilder(context, AppDatabase::class.java, "smartsave.db")
            // Only the old pre-release schemas (v1, v2) may be wiped. A future version
            // bump without a real Migration now fails loudly in testing instead of
            // silently deleting every captured number on users' phones.
            .fallbackToDestructiveMigrationFrom(1, 2)
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides
    fun provideContactCandidateDao(database: AppDatabase): ContactCandidateDao = database.contactCandidateDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindContactCandidateRepository(impl: ContactCandidateRepositoryImpl): ContactCandidateRepository

    @Binds
    abstract fun bindDeviceContactsProvider(impl: DeviceContactsProviderImpl): DeviceContactsProvider

    @Binds
    abstract fun bindCallLogProvider(impl: CallLogProviderImpl): CallLogProvider
}
