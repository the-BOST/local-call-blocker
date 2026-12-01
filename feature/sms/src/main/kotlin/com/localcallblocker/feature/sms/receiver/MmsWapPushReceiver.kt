package com.localcallblocker.feature.sms.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.localcallblocker.feature.sms.db.QuarantineRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * WAP_PUSH_DELIVER (MMS). Declaring this receiver is REQUIRED to hold the default
 * SMS role. Full MMS decoding is deliberately out of scope (a large undertaking
 * disproportionate to a filtering tool): incoming MMS are quarantined as a marker
 * so nothing is lost and the user is aware, but attachments are not rendered.
 */
@AndroidEntryPoint
class MmsWapPushReceiver : BroadcastReceiver() {

    @Inject lateinit var quarantine: QuarantineRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        scope.launch {
            try {
                quarantine.quarantine(
                    address = null,
                    body = "(MMS reçu — non décodé, mis en quarantaine)",
                    matchedRuleLabel = "MMS",
                    isMms = true,
                )
            } finally {
                pending.finish()
            }
        }
    }
}
