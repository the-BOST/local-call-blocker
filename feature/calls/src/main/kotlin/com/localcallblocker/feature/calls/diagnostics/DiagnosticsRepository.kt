package com.localcallblocker.feature.calls.diagnostics

import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.feature.calls.role.CallRoleManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Live health of the screening setup, shown on the diagnostics screen. */
data class DiagnosticsState(
    val roleHeld: Boolean,
    val roleAvailable: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val contactsPermissionGranted: Boolean,
    val lastScreenedAtMillis: Long,
    val blockingEnabled: Boolean,
) {
    /** True when everything needed for silent blocking is in place. */
    val isHealthy: Boolean
        get() = roleHeld && blockingEnabled
}

/**
 * Combines role/battery/permission state with the last-screened timestamp so the
 * UI can detect a silent loss of the role after a system update (role held =
 * false while the user believes protection is on).
 */
class DiagnosticsRepository(
    private val roleManager: CallRoleManager,
    private val settingsRepository: SettingsRepository,
) {
    /** Recomputed each time settings change; also re-read on manual refresh. */
    fun observe(): Flow<DiagnosticsState> =
        settingsRepository.settings.map { settings -> snapshot(settings.blockingEnabled, settings.lastScreenedAtMillis) }

    fun current(blockingEnabled: Boolean, lastScreenedAtMillis: Long): DiagnosticsState =
        snapshot(blockingEnabled, lastScreenedAtMillis)

    private fun snapshot(blockingEnabled: Boolean, lastScreenedAtMillis: Long) = DiagnosticsState(
        roleHeld = roleManager.isRoleHeld(),
        roleAvailable = roleManager.isRoleAvailable(),
        ignoringBatteryOptimizations = roleManager.isIgnoringBatteryOptimizations(),
        contactsPermissionGranted = roleManager.hasContactsPermission(),
        lastScreenedAtMillis = lastScreenedAtMillis,
        blockingEnabled = blockingEnabled,
    )
}
