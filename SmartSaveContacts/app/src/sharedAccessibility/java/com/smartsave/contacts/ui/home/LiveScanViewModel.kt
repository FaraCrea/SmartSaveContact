package com.smartsave.contacts.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsave.contacts.data.prefs.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LiveScanViewModel
    @Inject
    constructor(
        private val userPreferences: UserPreferences,
    ) : ViewModel() {
        val scanEnabled: StateFlow<Boolean> =
            userPreferences.liveScanEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

        fun setScanEnabled(enabled: Boolean) {
            viewModelScope.launch { userPreferences.setLiveScanEnabled(enabled) }
        }
    }
