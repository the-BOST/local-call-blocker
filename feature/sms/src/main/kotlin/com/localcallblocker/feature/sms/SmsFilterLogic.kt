package com.localcallblocker.feature.sms

import com.localcallblocker.core.model.Action

/**
 * What to do with an incoming SMS after the engine verdict. A REJECTed SMS is
 * quarantined locally (never written to the system inbox, never deleted
 * silently) so the user can review it.
 */
data class SmsDecision(
    val storeToInbox: Boolean,
    val notify: Boolean,
    val quarantine: Boolean,
)

object SmsFilterLogic {
    fun decide(action: Action): SmsDecision = when (action) {
        Action.ALLOW -> SmsDecision(storeToInbox = true, notify = true, quarantine = false)
        // SILENCE: delivered to the inbox but without a notification.
        Action.SILENCE -> SmsDecision(storeToInbox = true, notify = false, quarantine = false)
        Action.REJECT -> SmsDecision(storeToInbox = false, notify = false, quarantine = true)
    }
}
