package com.localcallblocker.core.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Journal retention policy. */
enum class Retention(val days: Int) {
    DAYS_30(30),
    DAYS_90(90),
    UNLIMITED(0),
    ;

    companion object {
        fun fromDays(days: Int): Retention = entries.firstOrNull { it.days == days } ?: DAYS_90
    }
}

/**
 * App-wide settings (not rules/profiles). Backed by DataStore Preferences.
 *
 * @property blockingEnabled master switch (Quick Settings tile toggles this).
 * @property activeProfileId the scheduled/base profile, or null for "no profile".
 * @property manualOverrideProfileId profile forced by the user, or null.
 * @property manualOverrideUntilMillis when the manual override expires (epoch ms).
 * @property skipCallLog whether blocked calls are hidden from the system call log
 *   (default false so the user can spot over-blocking).
 * @property smsModuleEnabled whether the optional SMS filtering is active.
 * @property retention journal retention policy.
 * @property regionOverride forced ISO region, or null to auto-detect.
 */
data class Settings(
    val blockingEnabled: Boolean = true,
    /** Default action when no profile is active and no rule matches (Équilibré=SILENCE, Strict=REJECT). */
    val baseDefaultAction: com.localcallblocker.core.model.Action = com.localcallblocker.core.model.Action.SILENCE,
    val activeProfileId: Long? = null,
    val manualOverrideProfileId: Long? = null,
    val manualOverrideUntilMillis: Long = 0,
    val skipCallLog: Boolean = false,
    val skipNotificationOnReject: Boolean = true,
    val smsModuleEnabled: Boolean = false,
    val retention: Retention = Retention.DAYS_90,
    val regionOverride: String? = null,
    val onboardingComplete: Boolean = false,
    /** Epoch ms of the last call the screening service processed (0 = never). */
    val lastScreenedAtMillis: Long = 0,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val BLOCKING = booleanPreferencesKey("blocking_enabled")
        val ACTIVE_PROFILE = longPreferencesKey("active_profile_id")
        val OVERRIDE_PROFILE = longPreferencesKey("override_profile_id")
        val OVERRIDE_UNTIL = longPreferencesKey("override_until_millis")
        val SKIP_CALL_LOG = booleanPreferencesKey("skip_call_log")
        val SKIP_NOTIF = booleanPreferencesKey("skip_notification_reject")
        val SMS_ENABLED = booleanPreferencesKey("sms_module_enabled")
        val RETENTION = intPreferencesKey("retention_days")
        val REGION = stringPreferencesKey("region_override")
        val ONBOARDING = booleanPreferencesKey("onboarding_complete")
        val LAST_SCREENED = longPreferencesKey("last_screened_at")
        val BASE_DEFAULT = stringPreferencesKey("base_default_action")
    }

    private fun Long.orNullIfNegative(): Long? = if (this < 0) null else this

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            blockingEnabled = p[Keys.BLOCKING] ?: true,
            baseDefaultAction = runCatching {
                com.localcallblocker.core.model.Action.valueOf(p[Keys.BASE_DEFAULT] ?: "SILENCE")
            }.getOrDefault(com.localcallblocker.core.model.Action.SILENCE),
            activeProfileId = (p[Keys.ACTIVE_PROFILE] ?: -1L).orNullIfNegative(),
            manualOverrideProfileId = (p[Keys.OVERRIDE_PROFILE] ?: -1L).orNullIfNegative(),
            manualOverrideUntilMillis = p[Keys.OVERRIDE_UNTIL] ?: 0,
            skipCallLog = p[Keys.SKIP_CALL_LOG] ?: false,
            skipNotificationOnReject = p[Keys.SKIP_NOTIF] ?: true,
            smsModuleEnabled = p[Keys.SMS_ENABLED] ?: false,
            retention = Retention.fromDays(p[Keys.RETENTION] ?: 90),
            regionOverride = p[Keys.REGION]?.takeIf { it.isNotBlank() },
            onboardingComplete = p[Keys.ONBOARDING] ?: false,
            lastScreenedAtMillis = p[Keys.LAST_SCREENED] ?: 0,
        )
    }

    suspend fun setLastScreenedAt(millis: Long) =
        context.dataStore.edit { it[Keys.LAST_SCREENED] = millis }.let {}

    suspend fun setBlockingEnabled(enabled: Boolean) =
        context.dataStore.edit { it[Keys.BLOCKING] = enabled }.let {}

    suspend fun setBaseDefaultAction(action: com.localcallblocker.core.model.Action) =
        context.dataStore.edit { it[Keys.BASE_DEFAULT] = action.name }.let {}

    suspend fun setActiveProfile(id: Long?) =
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE] = id ?: -1L }.let {}

    suspend fun setManualOverride(profileId: Long?, untilMillis: Long) =
        context.dataStore.edit {
            it[Keys.OVERRIDE_PROFILE] = profileId ?: -1L
            it[Keys.OVERRIDE_UNTIL] = untilMillis
        }.let {}

    suspend fun clearManualOverride() =
        context.dataStore.edit {
            it[Keys.OVERRIDE_PROFILE] = -1L
            it[Keys.OVERRIDE_UNTIL] = 0
        }.let {}

    suspend fun setSkipCallLog(value: Boolean) =
        context.dataStore.edit { it[Keys.SKIP_CALL_LOG] = value }.let {}

    suspend fun setSkipNotificationOnReject(value: Boolean) =
        context.dataStore.edit { it[Keys.SKIP_NOTIF] = value }.let {}

    suspend fun setSmsModuleEnabled(value: Boolean) =
        context.dataStore.edit { it[Keys.SMS_ENABLED] = value }.let {}

    suspend fun setRetention(retention: Retention) =
        context.dataStore.edit { it[Keys.RETENTION] = retention.days }.let {}

    suspend fun setRegionOverride(region: String?) =
        context.dataStore.edit {
            if (region.isNullOrBlank()) it.remove(Keys.REGION) else it[Keys.REGION] = region
        }.let {}

    suspend fun setOnboardingComplete(value: Boolean) =
        context.dataStore.edit { it[Keys.ONBOARDING] = value }.let {}
}
