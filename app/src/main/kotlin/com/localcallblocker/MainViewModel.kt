package com.localcallblocker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.core.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** null = still loading; true/false = onboarding done or not. */
@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
) : ViewModel() {
    val onboardingComplete: StateFlow<Boolean?> =
        settingsRepository.settings
            .map { it.onboardingComplete }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
