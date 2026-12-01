package com.localcallblocker.feature.calls.role

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import androidx.core.content.ContextCompat

/**
 * Thin wrapper over RoleManager for ROLE_CALL_SCREENING plus the adjacent health
 * signals shown on the diagnostics screen.
 *
 * Important: ROLE_CALL_SCREENING is exclusive — holding it disables Google
 * Phone's spam filter. This is surfaced explicitly during onboarding.
 */
class CallRoleManager(private val context: Context) {

    private val roleManager: RoleManager? =
        context.getSystemService(Context.ROLE_SERVICE) as? RoleManager

    fun isRoleAvailable(): Boolean =
        roleManager?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true

    fun isRoleHeld(): Boolean =
        roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true

    /** Intent to launch the system role-request dialog. Null if unavailable. */
    fun requestRoleIntent(): Intent? =
        roleManager?.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
}
