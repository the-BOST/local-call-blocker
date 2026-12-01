package com.localcallblocker.core.data.repository

import com.localcallblocker.core.data.settings.Settings
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.core.rules.RuleEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Keeps the singleton [RuleEngine]'s snapshot in sync with rules, profiles,
 * settings and the address book, rebuilding it off the hot path. Also caches the
 * latest [Settings] so the screening service can read skip flags without a disk
 * hit on the main thread.
 */
class SnapshotCoordinator(
    private val factory: RuleSnapshotFactory,
    private val engine: RuleEngine,
    private val ruleRepository: RuleRepository,
    private val profileRepository: ProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val contactsRepository: ContactsRepository,
) {
    @Volatile
    var latestSettings: Settings = Settings()
        private set

    /** True once at least one snapshot has been built in this process. */
    @Volatile
    var isInitialized: Boolean = false
        private set

    suspend fun refresh() {
        latestSettings = settingsRepository.settings.first()
        engine.updateSnapshot(factory.build())
        isInitialized = true
    }

    /** Starts observing all inputs; rebuilds the snapshot on any change. */
    fun start(scope: CoroutineScope) {
        combine(
            ruleRepository.observeRules(),
            profileRepository.observeProfiles(),
            settingsRepository.settings,
            contactsRepository.observeContactNumbers(),
        ) { _, _, _, _ -> Unit }
            .onEach { refresh() }
            .launchIn(scope)
    }

    /**
     * Used by the screening service on a cold process start: if no snapshot has
     * been built yet, build one synchronously within [timeoutMs]. Falls back to
     * the (safe) empty snapshot if it can't finish in time.
     */
    fun ensureInitializedBlocking(timeoutMs: Long = 2_500) {
        if (isInitialized) return
        runBlocking { withTimeoutOrNull(timeoutMs) { refresh() } }
    }
}
