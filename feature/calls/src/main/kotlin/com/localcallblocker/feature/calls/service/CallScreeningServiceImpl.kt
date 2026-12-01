package com.localcallblocker.feature.calls.service

import android.telecom.Call
import android.telecom.CallScreeningService
import com.localcallblocker.core.data.repository.JournalRepository
import com.localcallblocker.core.data.repository.RuleRepository
import com.localcallblocker.core.data.repository.SnapshotCoordinator
import com.localcallblocker.core.data.settings.SettingsRepository
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.BlockEvent
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.rules.Evaluation
import com.localcallblocker.core.rules.RuleEngine
import com.localcallblocker.core.rules.ScreeningRequest
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Intercepts incoming calls BEFORE they reach the InCallService (and thus before
 * any audio-focus request), so a blocked call makes no sound at all — the core
 * promise of the app.
 *
 * onScreenCall runs on the main thread under a ~5 s system budget. Evaluation is
 * pure in-memory (see [RuleEngine]); the only potentially blocking work is a
 * one-time snapshot build on a cold process start, bounded by a timeout.
 */
@AndroidEntryPoint
class CallScreeningServiceImpl : CallScreeningService() {

    @Inject lateinit var engine: RuleEngine
    @Inject lateinit var journal: JournalRepository
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var ruleRepository: RuleRepository
    @Inject lateinit var coordinator: SnapshotCoordinator

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(details: Call.Details) {
        val request = CallScreeningLogic.screeningRequest(details.callDirection, details.handle)
        if (request == null) {
            // Outgoing / non-incoming: respond empty immediately.
            respondToCall(details, CallResponse.Builder().build())
            return
        }

        // Cold start: make sure a snapshot exists (bounded). Safe fallback is the
        // empty snapshot (default SILENCE), never a hard block.
        coordinator.ensureInitializedBlocking()
        val settings = coordinator.latestSettings

        val evaluation: Evaluation? = try {
            engine.evaluate(request)
        } catch (t: Throwable) {
            null // defensive: engine already self-guards, but never block on a bug
        }
        val action = evaluation?.action ?: Action.ALLOW
        val decision = CallScreeningLogic.decision(action, settings)

        respondToCall(details, decision.toResponse())

        // Everything else off the main thread.
        val now = System.currentTimeMillis()
        ioScope.launch {
            settingsRepository.setLastScreenedAt(now)
            recordEvent(request, evaluation, action, now)
            // Auto-disable any rule whose regex blew the ReDoS budget.
            evaluation?.trippedRuleIds?.forEach { ruleRepository.setEnabled(it, false) }
        }
    }

    private fun ScreenDecision.toResponse(): CallResponse {
        return CallResponse.Builder()
            .setDisallowCall(disallow)
            .setRejectCall(reject)
            .setSilenceCall(silence)
            .setSkipCallLog(skipCallLog)
            .setSkipNotification(skipNotification)
            .build()
    }

    private suspend fun recordEvent(
        request: ScreeningRequest,
        evaluation: Evaluation?,
        action: Action,
        now: Long,
    ) {
        val settings = coordinator.latestSettings
        journal.record(
            BlockEvent(
                id = 0,
                timestampMillis = now,
                channel = Channel.CALL,
                normalizedNumber = evaluation?.normalizedNumber,
                rawNumber = request.rawNumber,
                verdict = action,
                matchedRuleId = evaluation?.matchedRuleId,
                matchedRuleLabel = evaluation?.matchedRuleLabel,
                evalMicros = evaluation?.evalMicros ?: 0,
                profileId = settings.activeProfileId,
                profileName = null,
                failureMarker = evaluation?.failure ?: false,
            ),
        )
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
