package com.localcallblocker

import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Founding invariant of Local Call Blocker: the app is 100% offline. This test reads
 * the *merged* manifest (so a transitive dependency sneaking the permission in
 * is caught too) and fails the build if INTERNET is ever requested.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoInternetPermissionTest {

    @Test
    fun `merged manifest never requests INTERNET permission`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val pkg = context.packageName
        val info = context.packageManager.getPackageInfo(
            pkg,
            PackageManager.GET_PERMISSIONS,
        )
        val requested = info.requestedPermissions?.toList().orEmpty()

        assertFalse(
            "Local Call Blocker must stay fully offline: INTERNET must never appear " +
                "in the merged manifest. Requested permissions = $requested",
            requested.contains(android.Manifest.permission.INTERNET),
        )
    }
}
