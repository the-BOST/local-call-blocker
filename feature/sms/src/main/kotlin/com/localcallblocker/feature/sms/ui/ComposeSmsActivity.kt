package com.localcallblocker.feature.sms.ui

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

/**
 * Handles sms:/smsto:/mms:/mmsto: intents. Declaring an activity for these
 * schemes is REQUIRED to hold the default SMS role. Intentionally minimal (a
 * plain view, no Compose dependency) — Local Call Blocker is a filter, not a full
 * messenger.
 */
class ComposeSmsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val recipient = intent?.data?.schemeSpecificPart
        val text = if (recipient.isNullOrBlank()) {
            "Local Call Blocker filtre les SMS mais n'est pas un client de messagerie complet."
        } else {
            "Rédaction vers $recipient non prise en charge : Local Call Blocker se concentre sur le filtrage."
        }
        setContentView(
            TextView(this).apply {
                this.text = text
                gravity = Gravity.CENTER
                setPadding(48, 48, 48, 48)
            },
        )
    }
}
