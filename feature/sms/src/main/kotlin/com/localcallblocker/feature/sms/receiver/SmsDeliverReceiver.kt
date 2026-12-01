package com.localcallblocker.feature.sms.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.localcallblocker.core.data.repository.JournalRepository
import com.localcallblocker.core.data.repository.RuleRepository
import com.localcallblocker.core.data.repository.SnapshotCoordinator
import com.localcallblocker.core.model.BlockEvent
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.rules.RuleEngine
import com.localcallblocker.core.rules.ScreeningRequest
import com.localcallblocker.feature.sms.SmsFilterLogic
import com.localcallblocker.feature.sms.SmsNotifications
import com.localcallblocker.feature.sms.SmsWriter
import com.localcallblocker.feature.sms.db.QuarantineRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives SMS_DELIVER — only the default SMS app gets this, and it is the only
 * point where an SMS can be suppressed (kept out of the inbox) rather than merely
 * observed. Runs the same rule engine as calls, on [Channel.SMS].
 */
@AndroidEntryPoint
class SmsDeliverReceiver : BroadcastReceiver() {

    @Inject lateinit var engine: RuleEngine
    @Inject lateinit var coordinator: SnapshotCoordinator
    @Inject lateinit var quarantine: QuarantineRepository
    @Inject lateinit var writer: SmsWriter
    @Inject lateinit var journal: JournalRepository
    @Inject lateinit var ruleRepository: RuleRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return
        val address = messages.first().originatingAddress
        val body = messages.joinToString("") { it.messageBody ?: "" }

        val pending = goAsync()
        scope.launch {
            try {
                if (!coordinator.isInitialized) coordinator.refresh()
                val eval = engine.evaluate(ScreeningRequest(address, Channel.SMS, body))
                val decision = SmsFilterLogic.decide(eval.action)
                val now = System.currentTimeMillis()

                if (decision.storeToInbox) writer.writeInbox(address, body, now)
                if (decision.notify) SmsNotifications.notifyIncoming(context, address, body)
                if (decision.quarantine) quarantine.quarantine(address, body, eval.matchedRuleLabel)

                eval.trippedRuleIds.forEach { ruleRepository.setEnabled(it, false) }

                journal.record(
                    BlockEvent(
                        id = 0,
                        timestampMillis = now,
                        channel = Channel.SMS,
                        normalizedNumber = eval.normalizedNumber,
                        rawNumber = address,
                        verdict = eval.action,
                        matchedRuleId = eval.matchedRuleId,
                        matchedRuleLabel = eval.matchedRuleLabel,
                        evalMicros = eval.evalMicros,
                        profileId = coordinator.latestSettings.activeProfileId,
                        profileName = null,
                        failureMarker = eval.failure,
                    ),
                )
            } finally {
                pending.finish()
            }
        }
    }
}
