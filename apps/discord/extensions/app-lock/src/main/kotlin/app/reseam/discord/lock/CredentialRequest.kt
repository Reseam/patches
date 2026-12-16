// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.lock

import android.app.Activity
import android.app.Fragment
import android.app.KeyguardManager
import android.content.Intent
import app.reseam.discord.settings.DiscordStrings

private const val TAG = "ReseamCredential"
private const val REQUEST_CODE = 0x57C5

/** A framework fragment receives the result without requiring the host to forward it. */
@Suppress("DEPRECATION")
class CredentialRequest : Fragment() {
    // Not kept across recreation: the rebuilt activity has a lock screen of its own.
    internal var onResult: ((confirmed: Boolean) -> Unit)? = null

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        fragmentManager!!.beginTransaction().remove(this).commitAllowingStateLoss()
        onResult?.invoke(resultCode == Activity.RESULT_OK)
    }
}

/** Asks on Android's own screen, which takes a fingerprint or face as well and needs no permission. */
@Suppress("DEPRECATION")
internal fun confirmCredential(activity: Activity, onResult: (confirmed: Boolean) -> Unit) {
    val intent = activity.getSystemService(KeyguardManager::class.java).createConfirmDeviceCredentialIntent(DiscordStrings.appLocked, null)
    val request = CredentialRequest().apply { this.onResult = onResult }
    activity.fragmentManager!!.beginTransaction().add(request, TAG).commitNowAllowingStateLoss()
    request.startActivityForResult(intent, REQUEST_CODE)
}
