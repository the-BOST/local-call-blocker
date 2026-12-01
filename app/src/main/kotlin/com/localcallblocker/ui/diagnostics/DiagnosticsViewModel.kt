package com.localcallblocker.ui.diagnostics

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.feature.calls.diagnostics.DiagnosticsRepository
import com.localcallblocker.feature.calls.diagnostics.DiagnosticsState
import com.localcallblocker.feature.calls.role.CallRoleManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    private val diagnosticsRepository: DiagnosticsRepository,
    private val roleManager: CallRoleManager,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    // Bumped to force a re-read after the user returns from a system dialog.
    private val refreshTick = MutableStateFlow(0)

    val state: StateFlow<DiagnosticsState?> =
        combine(diagnosticsRepository.observe(), refreshTick) { s, _ -> s }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun refresh() { refreshTick.value++ }

    fun roleRequestIntent(): Intent? = roleManager.requestRoleIntent()
}
