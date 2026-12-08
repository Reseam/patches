// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.deezer.proxy

import android.os.SystemClock
import app.reseam.bundle.Logger
import app.reseam.deezer.settings.RegionSettings
import org.json.JSONObject

private const val ENROLL_RETRY_MS = 60_000L

internal object ProxyCredential {
    private var enrollAfter = 0L

    @Synchronized
    fun current(): String? = RegionSettings.proxyCredential.value.ifEmpty { null } ?: enroll()

    /** Drops [credential] after the proxy refused it, unless another request already enrolled again. */
    @Synchronized
    fun discard(credential: String) {
        if (RegionSettings.proxyCredential.value == credential) RegionSettings.proxyCredential.reset()
    }

    private fun enroll(): String? {
        if (SystemClock.elapsedRealtime() < enrollAfter) return null
        return runCatching { requestJson("${PROXY_API}installations", JSONObject().put("app", "deezer")).getString("credential") }
            .onSuccess { RegionSettings.proxyCredential.value = it }
            .onFailure {
                enrollAfter = SystemClock.elapsedRealtime() + ENROLL_RETRY_MS
                Logger.error(it) { "Proxy enrollment failed" }
            }
            .getOrNull()
    }
}
