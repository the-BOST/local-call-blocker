package com.localcallblocker.feature.calls.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.localcallblocker.feature.calls.role.CallRoleManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Daily check that the ROLE_CALL_SCREENING role is still held. Manufacturer
 * blockers (MIUI/One UI/ColorOS) or system updates can silently revoke it; if
 * lost, the user is notified so protection isn't off without their knowledge.
 */
@HiltWorker
class RoleCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val roleManager: CallRoleManager,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!roleManager.isRoleHeld()) {
            CallNotifications.notify(
                applicationContext,
                CallNotifications.ID_ROLE_LOST,
                "Protection désactivée",
                "Local Call Blocker n'est plus l'application de filtrage d'appels. " +
                    "Ouvre l'app pour réactiver la protection.",
            )
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "role_check_daily"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RoleCheckWorker>(1, TimeUnit.DAYS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
