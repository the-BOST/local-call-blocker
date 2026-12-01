package com.localcallblocker.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.localcallblocker.core.data.repository.ProfileRepository
import com.localcallblocker.core.data.repository.SnapshotCoordinator
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.core.rules.ScheduleResolver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Drives automatic profile switching from [com.localcallblocker.core.model.Schedule]s
 * using AlarmManager. On API 31+ exact alarms may be restricted; we fall back to
 * an inexact allow-while-idle alarm rather than failing.
 */
@Singleton
class ProfileScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val profileRepository: ProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val coordinator: SnapshotCoordinator,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val zone: ZoneId get() = ZoneId.systemDefault()

    /** Resolve the current scheduled profile, apply it, and program the next switch. */
    suspend fun applyAndReschedule(now: LocalDateTime = LocalDateTime.now(zone)) {
        val schedules = profileRepository.getAllSchedules()
        val resolved = ScheduleResolver.activeProfileId(schedules, now)

        // Only the scheduled base profile is set here; a manual override (handled
        // by Settings.effectiveProfileId) still takes precedence at eval time.
        val current = settingsRepository.settings.first().activeProfileId
        if (resolved != current) {
            settingsRepository.setActiveProfile(resolved)
            coordinator.refresh()
        }

        val next = ScheduleResolver.nextTransition(schedules, now) ?: return
        // atZone resolves DST gaps forward (e.g. 02:30 -> 03:30 on spring-forward).
        val triggerMillis = next.atZone(zone).toInstant().toEpochMilli()
        setAlarm(triggerMillis)
    }

    private fun setAlarm(triggerMillis: Long) {
        val pi = pendingIntent()
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        } else {
            // Inexact fallback: switching may be delayed a little, but never fails.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        }
    }

    fun cancel() = alarmManager.cancel(pendingIntent())

    private fun pendingIntent(): PendingIntent {
        val intent = Intent(context, ProfileSwitchReceiver::class.java).apply {
            action = ProfileSwitchReceiver.ACTION_SWITCH
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val REQUEST_CODE = 4201
    }
}
