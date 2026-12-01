package com.localcallblocker.feature.sms.role

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import com.localcallblocker.feature.sms.receiver.MmsWapPushReceiver
import com.localcallblocker.feature.sms.receiver.SmsDeliverReceiver
import com.localcallblocker.feature.sms.service.HeadlessSmsSendService
import com.localcallblocker.feature.sms.ui.ComposeSmsActivity

/**
 * Manages the default-SMS-app role and the SMS components.
 *
 * The SMS components are declared `android:enabled="false"` so that, while the
 * module is off, the app neither behaves as an SMS app nor requests the SMS role
 * (and thus never obtains the SMS permissions). Enabling the module flips the
 * components on and requests the role; disabling flips them back off.
 */
class SmsRoleManager(private val context: Context) {

    private val roleManager: RoleManager? =
        context.getSystemService(Context.ROLE_SERVICE) as? RoleManager

    fun isDefaultSmsApp(): Boolean =
        Telephony.Sms.getDefaultSmsPackage(context) == context.packageName

    fun requestRoleIntent(): Intent? =
        roleManager?.createRequestRoleIntent(RoleManager.ROLE_SMS)

    fun setComponentsEnabled(enable: Boolean) {
        val state = if (enable) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        listOf(
            SmsDeliverReceiver::class.java,
            MmsWapPushReceiver::class.java,
            HeadlessSmsSendService::class.java,
            ComposeSmsActivity::class.java,
        ).forEach { clazz ->
            context.packageManager.setComponentEnabledSetting(
                ComponentName(context, clazz),
                state,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
