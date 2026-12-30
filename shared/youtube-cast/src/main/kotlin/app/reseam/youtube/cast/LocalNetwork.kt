// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

private const val ANDROID_17 = 37
private const val ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val REQUEST = 0x5ea

/** Android 17 lets an app that targets it reach local devices only with a permission. Older targets don't need it. */
internal object LocalNetwork {
    private var asked = false

    fun isAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < ANDROID_17 ||
            context.applicationInfo.targetSdkVersion < ANDROID_17 ||
            context.checkSelfPermission(ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED

    /** Android stops asking after a refusal, which leaves the app's page in its settings. */
    fun ask(activity: Activity) {
        if (asked && !activity.shouldShowRequestPermissionRationale(ACCESS_LOCAL_NETWORK)) {
            activity.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null))
            )
        } else {
            asked = true
            activity.requestPermissions(arrayOf(ACCESS_LOCAL_NETWORK), REQUEST)
        }
    }
}
