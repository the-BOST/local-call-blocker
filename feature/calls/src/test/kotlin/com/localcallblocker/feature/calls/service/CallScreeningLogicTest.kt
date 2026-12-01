package com.localcallblocker.feature.calls.service

import android.net.Uri
import android.telecom.Call
import com.localcallblocker.core.data.settings.Settings
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.rules.Evaluation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CallScreeningLogicTest {

    // --- screeningRequest ---

    @Test
    fun `outgoing call is ignored`() {
        val req = CallScreeningLogic.screeningRequest(
            Call.Details.DIRECTION_OUTGOING,
            Uri.fromParts("tel", "+33612345678", null),
        )
        assertNull(req)
    }

    @Test
    fun `incoming call extracts the raw number`() {
        val req = CallScreeningLogic.screeningRequest(
            Call.Details.DIRECTION_INCOMING,
            Uri.fromParts("tel", "+33612345678", null),
        )
        assertEquals("+33612345678", req?.rawNumber)
    }

    @Test
    fun `incoming call with no handle is anonymous`() {
        val req = CallScreeningLogic.screeningRequest(Call.Details.DIRECTION_INCOMING, null)
        assertNull(req?.rawNumber) // null number → ANONYMOUS handling
    }

    // --- decision mapping (1:1 with the CallResponse fields) ---

    @Test
    fun `ALLOW produces an empty response`() {
        val d = CallScreeningLogic.decision(Action.ALLOW, Settings())
        assertEquals(ScreenDecision.ALLOW, d)
        assertFalse(d.disallow); assertFalse(d.reject); assertFalse(d.silence)
    }

    @Test
    fun `SILENCE silences without disallowing`() {
        val d = CallScreeningLogic.decision(Action.SILENCE, Settings())
        assertTrue(d.silence)
        assertFalse(d.disallow); assertFalse(d.reject)
    }

    @Test
    fun `REJECT disallows and rejects with default skip settings`() {
        val d = CallScreeningLogic.decision(Action.REJECT, Settings())
        assertTrue(d.disallow); assertTrue(d.reject)
        assertFalse(d.silence)
        assertFalse(d.skipCallLog) // default: keep call log so users spot over-blocking
        assertTrue(d.skipNotification) // default: skip notification on reject
    }

    @Test
    fun `REJECT honors user skip settings`() {
        val d = CallScreeningLogic.decision(
            Action.REJECT,
            Settings(skipCallLog = true, skipNotificationOnReject = false),
        )
        assertTrue(d.skipCallLog)
        assertFalse(d.skipNotification)
    }

    // --- fallback contract ---

    @Test
    fun `null evaluation falls back to ALLOW`() {
        // Mirrors the service: (evaluation?.action ?: ALLOW) when the engine
        // itself somehow returns nothing / throws.
        val evaluation: Evaluation? = null
        val action = evaluation?.action ?: Action.ALLOW
        assertEquals(ScreenDecision.ALLOW, CallScreeningLogic.decision(action, Settings()))
    }
}
