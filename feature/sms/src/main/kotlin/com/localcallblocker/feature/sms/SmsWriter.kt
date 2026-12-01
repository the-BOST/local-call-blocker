package com.localcallblocker.feature.sms

import android.content.ContentValues
import android.content.Context
import android.provider.Telephony

/**
 * Writes messages into the system SMS provider. Only possible while Local Call Blocker
 * is the default SMS app — that is precisely why the module requires the SMS
 * role: a non-default app cannot write (nor suppress) SMS.
 */
class SmsWriter(private val context: Context) {

    /** Stores an incoming (allowed) message in the system inbox. */
    fun writeInbox(address: String?, body: String, timestampMillis: Long) {
        val values = ContentValues().apply {
            put(Telephony.Sms.Inbox.ADDRESS, address)
            put(Telephony.Sms.Inbox.BODY, body)
            put(Telephony.Sms.Inbox.DATE, timestampMillis)
            put(Telephony.Sms.Inbox.READ, 0)
            put(Telephony.Sms.Inbox.SEEN, 0)
        }
        runCatching {
            context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
        }
    }

    /** Stores a sent message in the system Sent box (used by the compose flow). */
    fun writeSent(address: String, body: String, timestampMillis: Long = System.currentTimeMillis()) {
        val values = ContentValues().apply {
            put(Telephony.Sms.Sent.ADDRESS, address)
            put(Telephony.Sms.Sent.BODY, body)
            put(Telephony.Sms.Sent.DATE, timestampMillis)
            put(Telephony.Sms.Sent.READ, 1)
            put(Telephony.Sms.Sent.SEEN, 1)
        }
        runCatching {
            context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
        }
    }
}
