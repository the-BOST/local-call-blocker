package com.localcallblocker.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.localcallblocker.feature.calls.work.RoleCheckWorker
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Fired by AlarmManager at each scheduled profile boundary: re-resolves the
 * active profile, republishes the snapshot, and programs the next alarm.
 */
@AndroidEntryPoint
class ProfileSwitchReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: ProfileScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SWITCH) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                scheduler.applyAndReschedule()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SWITCH = "com.localcallblocker.action.PROFILE_SWITCH"
    }
}

/** Reprograms the profile alarm and the daily role check after a reboot. */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: ProfileScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        RoleCheckWorker.schedule(context)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                scheduler.applyAndReschedule()
            } finally {
                pending.finish()
            }
        }
    }
}
