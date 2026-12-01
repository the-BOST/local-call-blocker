package com.localcallblocker.feature.sms.service

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Handles ACTION_RESPOND_VIA_MESSAGE (quick "reply with message" from the phone
 * app). Declaring it is REQUIRED to hold the default SMS role. Implemented
 * minimally: the messaging surface here is intentionally basic (filtering, not a
 * full messenger), so we accept the intent without composing a quick reply.
 */
class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // No-op: we don't offer quick canned replies. Stop immediately.
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
