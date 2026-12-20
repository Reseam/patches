// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.Account
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.io.IOException

/** A token request Reseam Keyring could not send to Google. */
internal class KeyringRequest(val account: Account, val type: String)

private var asked = false

/**
 * Set while Reseam Keyring can't reach Google though this app can. Phones such as Xiaomi's take the network
 * away from apps whose battery use they restrict, and the app reads the failed tokens as being offline.
 */
@Volatile
internal var keyringOffline: KeyringRequest? = null
    private set

/** Records [request] when this app is online, and asks once a run to let Reseam Keyring use the network. */
internal fun Context.keyringCouldNotConnect(request: KeyringRequest) {
    if (!isOnline()) return
    keyringOffline = request
    if (asked) return
    asked = true
    startActivity(Intent(this, KeyringBlockedActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

internal fun keyringConnected() {
    keyringOffline = null
}

/** Whether Reseam Keyring gets [request] through to Google now, whatever Google answers. */
internal fun Context.keyringReaches(request: KeyringRequest): Boolean =
    try {
        GoogleAccounts(this).token(request.account, request.type)
        true
    } catch (_: AuthException) {
        keyringConnected()
        true
    } catch (_: IOException) {
        false
    }

private fun Context.isOnline(): Boolean {
    val connectivity = getSystemService(ConnectivityManager::class.java)
    return connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
}
