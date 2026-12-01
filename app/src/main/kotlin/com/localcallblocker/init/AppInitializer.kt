package com.localcallblocker.init

import android.content.Context
import com.localcallblocker.core.data.repository.JournalRepository
import com.localcallblocker.core.data.repository.ProfileRepository
import com.localcallblocker.core.data.repository.SnapshotCoordinator
import com.localcallblocker.core.data.seed.SeedLoader
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Profile
import com.localcallblocker.feature.calls.work.CallNotifications
import com.localcallblocker.feature.calls.work.RoleCheckWorker
import com.localcallblocker.schedule.ProfileScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * One-shot process startup: seed rules + default profiles on first install,
 * start the snapshot sync, schedule the daily role check + profile switching,
 * purge the journal per retention, and create the notification channel.
 */
@Singleton
class AppInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val coordinator: SnapshotCoordinator,
    private val seedLoader: SeedLoader,
    private val profileRepository: ProfileRepository,
    private val profileScheduler: ProfileScheduler,
    private val journalRepository: JournalRepository,
    private val settingsRepository: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun initialize() {
        CallNotifications.ensureChannel(context)
        RoleCheckWorker.schedule(context)

        scope.launch {
            seedLoader.seedIfEmpty()
            seedProfilesIfEmpty()
            coordinator.refresh()
            profileScheduler.applyAndReschedule()
            val settings = settingsRepository.settings.first()
            journalRepository.purge(settings.retention.days, System.currentTimeMillis())
        }
        coordinator.start(scope)
    }

    private suspend fun seedProfilesIfEmpty() {
        if (profileRepository.count() > 0) return
        // Paranoïa (REJECT) exists but is never auto-activated without an explicit
        // user action (no schedule points to it by default).
        listOf(
            Profile(0, "Jour", Action.SILENCE),
            Profile(0, "Nuit", Action.SILENCE),
            Profile(0, "Réunion", Action.REJECT),
            Profile(0, "Paranoïa", Action.REJECT),
        ).forEach { profileRepository.upsert(it) }
    }
}
