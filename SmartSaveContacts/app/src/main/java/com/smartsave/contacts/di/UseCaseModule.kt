package com.smartsave.contacts.di

import android.content.Context
import com.smartsave.contacts.autosave.AutoSaveHandler
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.repository.ContactCandidateRepository
import com.smartsave.contacts.domain.repository.DeviceContactsProvider
import com.smartsave.contacts.domain.usecase.ExtractAndStageCandidatesUseCase
import com.smartsave.contacts.export.ContactsProviderWriter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {
    @Provides
    fun provideExtractAndStageCandidatesUseCase(
        repository: ContactCandidateRepository,
        deviceContactsProvider: DeviceContactsProvider,
        userPreferences: UserPreferences,
        autoSaveHandler: AutoSaveHandler,
    ): ExtractAndStageCandidatesUseCase =
        ExtractAndStageCandidatesUseCase(
            repository = repository,
            deviceContactsProvider = deviceContactsProvider,
            defaultRegion = { userPreferences.getDefaultRegion() },
            onStaged = { autoSaveHandler.handle(it) },
        )

    @Provides
    fun provideContactsProviderWriter(
        @ApplicationContext context: Context,
    ): ContactsProviderWriter = ContactsProviderWriter(context)
}
