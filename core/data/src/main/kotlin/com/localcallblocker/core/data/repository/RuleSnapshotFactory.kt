package com.localcallblocker.core.data.repository

import com.localcallblocker.core.data.phone.RegionProvider
import com.localcallblocker.core.data.settings.Settings
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.rules.PhoneNormalizer
import com.localcallblocker.core.rules.RuleSnapshot
import kotlinx.coroutines.flow.first

/** The profile that should be active right now given manual overrides. */
fun Settings.effectiveProfileId(nowMillis: Long): Long? =
    if (manualOverrideProfileId != null && nowMillis < manualOverrideUntilMillis) {
        manualOverrideProfileId
    } else {
        activeProfileId
    }

/**
 * Assembles an immutable [RuleSnapshot] from the current rules, active profile,
 * address book and region. Called off the hot path (background) whenever any of
 * those inputs change; the result is published to the engine via a volatile ref.
 */
class RuleSnapshotFactory(
    private val ruleRepository: RuleRepository,
    private val profileRepository: ProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val contactsRepository: ContactsRepository,
    private val normalizer: PhoneNormalizer,
    private val regionProvider: RegionProvider,
) {
    suspend fun build(nowMillis: Long = System.currentTimeMillis()): RuleSnapshot {
        val settings = settingsRepository.settings.first()
        val activeProfileId = settings.effectiveProfileId(nowMillis)
        val profile = activeProfileId?.let { profileRepository.getProfile(it) }
        val defaultAction = profile?.defaultAction ?: settings.baseDefaultAction
        val rules = ruleRepository.getRules()
        val contacts = contactsRepository.getContactNumbers()
        val region = settings.regionOverride ?: regionProvider.currentRegion()

        // When blocking is disabled, everything passes through (ALLOW default,
        // no rules) — the engine stays a no-op without special-casing callers.
        if (!settings.blockingEnabled) {
            return RuleSnapshot.build(
                rules = emptyList(),
                activeProfileId = activeProfileId,
                defaultAction = Action.ALLOW,
                contactNumbers = contacts,
                region = region,
                normalizer = normalizer,
            )
        }

        return RuleSnapshot.build(
            rules = rules,
            activeProfileId = activeProfileId,
            defaultAction = defaultAction,
            contactNumbers = contacts,
            region = region,
            normalizer = normalizer,
        )
    }
}
