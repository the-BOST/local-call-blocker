package com.localcallblocker.feature.calls.service

import android.net.Uri
import android.telecom.Call
import com.localcallblocker.core.data.settings.Settings
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.rules.ScreeningRequest

/**
 * The decision the screening service will translate into a
 * [android.telecom.CallScreeningService.CallResponse]. Kept as a plain data
 * class so the mapping is unit-testable without constructing framework objects.
 */
data class ScreenDecision(
    val disallow: Boolean,
    val reject: Boolean,
    val silence: Boolean,
    val skipCallLog: Boolean,
    val skipNotification: Boolean,
) {
    companion object {
        /** ALLOW: an empty response — the call proceeds untouched. */
        val ALLOW = ScreenDecision(
            disallow = false, reject = false, silence = false,
            skipCallLog = false, skipNotification = false,
        )
    }
}

/** Pure screening logic, isolated from the Android service for testing. */
object CallScreeningLogic {

    /**
     * Builds the engine request from raw call fields, or null when the call must
     * be ignored (not incoming). A null [handle] means the number was withheld
     * → routed to ANONYMOUS handling by the engine.
     */
    fun screeningRequest(callDirection: Int, handle: Uri?): ScreeningRequest? {
        if (callDirection != Call.Details.DIRECTION_INCOMING) return null
        val rawNumber = handle?.schemeSpecificPart?.takeIf { it.isNotBlank() }
        return ScreeningRequest(rawNumber = rawNumber, channel = Channel.CALL)
    }

    /**
     * Maps an engine [action] to a screening decision, honoring user skip
     * settings. SILENCE relies on setSilenceCall (API 29+, always available at
     * minSdk 29). REJECT disallows + rejects so nothing reaches audio focus.
     */
    fun decision(action: Action, settings: Settings): ScreenDecision = when (action) {
        Action.ALLOW -> ScreenDecision.ALLOW
        Action.SILENCE -> ScreenDecision(
            disallow = false, reject = false, silence = true,
            skipCallLog = false, skipNotification = false,
        )
        Action.REJECT -> ScreenDecision(
            disallow = true, reject = true, silence = false,
            // skipCallLog defaults false so users can spot over-blocking.
            skipCallLog = settings.skipCallLog,
            skipNotification = settings.skipNotificationOnReject,
        )
    }
}
