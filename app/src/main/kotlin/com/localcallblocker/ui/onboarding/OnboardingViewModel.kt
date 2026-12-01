package com.localcallblocker.ui.onboarding

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.core.model.Action
import com.localcallblocker.feature.calls.role.CallRoleManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val roleManager: CallRoleManager,
) : ViewModel() {

    fun roleRequestIntent(): Intent? = roleManager.requestRoleIntent()
    fun isRoleHeld(): Boolean = roleManager.isRoleHeld()

    fun setFilterLevel(strict: Boolean) = viewModelScope.launch {
        settingsRepository.setBaseDefaultAction(if (strict) Action.REJECT else Action.SILENCE)
    }

    fun setSmsModule(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setSmsModuleEnabled(enabled)
    }

    fun complete() = viewModelScope.launch {
        settingsRepository.setOnboardingComplete(true)
    }
}
