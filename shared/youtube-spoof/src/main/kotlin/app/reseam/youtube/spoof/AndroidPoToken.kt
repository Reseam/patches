// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AndroidPoToken")

package app.reseam.youtube.spoof

import android.os.SystemClock
import android.util.Base64
import app.reseam.bundle.Logger
import app.reseam.bundle.isMainThread
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import app.reseam.youtube.web.droidguardReady
import app.reseam.youtube.web.mintAndroidToken

private const val INTEGRITY_MODE = 1
private const val MINT_TIMEOUT_MILLISECONDS = 10_000L
private const val READY_TIMEOUT_MILLISECONDS = 3_000L
private const val READY_TTL_MILLISECONDS = 60_000L

/**
 * Whether the token server can supply native tokens. The client is chosen before the app asks for
 * one, so a server without DroidGuard sessions must be known up front for playback to fall through
 * to the next client.
 */
internal object NativeTokens {
    private var checkedAt: Long? = null
    private var ready = false

    @Synchronized
    fun available(deadline: Long): Boolean {
        val now = SystemClock.elapsedRealtime()
        checkedAt?.takeIf { now - it < READY_TTL_MILLISECONDS }?.let { return ready }
        ready =
            try {
                droidguardReady(minOf(deadline, now + READY_TIMEOUT_MILLISECONDS))
            } catch (exception: Exception) {
                Logger.info(exception) { "Token server readiness check failed" }
                false
            }
        checkedAt = now
        return ready
    }

    // A failed mint can be the network as much as the server, so it only forces a fresh check.
    @Synchronized
    fun recheck() {
        checkedAt = null
    }
}

/**
 * The app's session token: whether it is ours, and the holder that caches it. When playback first
 * falls back to the native client in a session the app started without our token, the holder is
 * asked to mint again, and that mint gets ours.
 */
internal object SessionToken {
    private var holder: Any? = null
    private var supplied = false
    private var requested = false

    @Synchronized
    fun held(by: Any) {
        holder = by
    }

    @Synchronized
    fun supplied() {
        supplied = true
        requested = false
    }

    @Synchronized
    fun requested() = requested

    fun nativePlaybackStarted() {
        val holder =
            synchronized(this) {
                if (supplied || requested) return
                holder?.also { requested = true }
            } ?: return
        Logger.debug { "Asking the app for a new integrity token for native playback" }
        refreshToken(holder)
    }
}

@Export
fun setTokenHolder(holder: Any) = SessionToken.held(holder)

// The holder's own refresh: it drops the cached token and mints again.
@Export external fun refreshToken(holder: Any)

/**
 * Supplies the integrity token the native Android client needs, minted by the Reseam token server
 * from a genuine Play Services session. The app keeps its own streams; only the token is replaced.
 */
@Export
fun mintNativePoToken(binding: ByteArray?, mode: Int): ByteArray? {
    if (mode != INTEGRITY_MODE || binding == null || !isSpoofingEnabled()) return null
    // The token is bound to the account and serves the session. YouTube Music asks for it once, at
    // startup, before any video plays, so it gets one then only if the chosen client is the native one.
    val native = InstalledStreams.currentIsNative() ?: StreamingDataRequest.prefersNative()
    if (!native && !SessionToken.requested()) return null
    // The native client mints off the main thread; never block it if that ever changes.
    if (isMainThread()) return null
    return try {
        val token = mintAndroidToken(binding, SystemClock.elapsedRealtime() + MINT_TIMEOUT_MILLISECONDS)
        SessionToken.supplied()
        Logger.debug { "Supplied a server integrity token for native playback" }
        Base64.decode(token, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    } catch (exception: Exception) {
        // The app cancels a mint when playback moves on before it completes; that says nothing about the server.
        if (exception.isInterruption) {
            Logger.debug { "Native integrity token mint cancelled" }
            Thread.currentThread().interrupt()
            return null
        }
        Logger.error(exception) { "Could not mint a native integrity token" }
        NativeTokens.recheck()
        null
    }
}
