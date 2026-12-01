package com.localcallblocker.feature.sms

import com.localcallblocker.core.model.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsFilterLogicTest {

    @Test
    fun `ALLOW is stored to inbox and notified`() {
        val d = SmsFilterLogic.decide(Action.ALLOW)
        assertTrue(d.storeToInbox)
        assertTrue(d.notify)
        assertFalse(d.quarantine)
    }

    @Test
    fun `SILENCE is stored to inbox without notification`() {
        val d = SmsFilterLogic.decide(Action.SILENCE)
        assertTrue(d.storeToInbox)
        assertFalse(d.notify)
        assertFalse(d.quarantine)
    }

    @Test
    fun `REJECT is quarantined, never stored, never notified`() {
        val d = SmsFilterLogic.decide(Action.REJECT)
        assertFalse(d.storeToInbox)
        assertFalse(d.notify)
        assertTrue(d.quarantine)
    }
}
