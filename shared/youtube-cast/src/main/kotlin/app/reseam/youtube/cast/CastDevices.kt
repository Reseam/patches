// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import app.reseam.bundle.Logger
import app.reseam.bundle.mainThreadHandler
import java.io.Closeable
import java.net.Inet4Address
import java.net.InetSocketAddress

private const val SERVICE_TYPE = "_googlecast._tcp"
private const val HAS_SCREEN = 1
private const val RESOLVE_AGAIN_MILLISECONDS = 200L

// Google documents these codecs for these models; a device under any other name gets H.264.
private val codecs = mapOf("Chromecast Ultra" to PictureCodec.VP9, "Google TV Streamer" to PictureCodec.AV1)

/** Tells [onChange] the Google Cast devices on the network, each time they change, until the result is closed. All on the main thread. */
internal fun watchCastDevices(context: Context, onChange: (List<CastDevice>) -> Unit): Closeable =
    Discovery(context.getSystemService(NsdManager::class.java), onChange)

private class Discovery(private val network: NsdManager, private val onChange: (List<CastDevice>) -> Unit) :
    NsdManager.DiscoveryListener, Closeable {
    private val main = mainThreadHandler()
    private val devices = mutableMapOf<String, CastDevice>()
    private var closed = false

    init {
        network.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, this)
    }

    override fun onServiceFound(service: NsdServiceInfo) = resolve(service)

    override fun onServiceLost(service: NsdServiceInfo) = report { devices -= service.serviceName }

    override fun onStartDiscoveryFailed(type: String, error: Int) {
        Logger.warn { "Cast discovery failed: $error" }
        main.post { closed = true }
    }

    override fun onStopDiscoveryFailed(type: String, error: Int) = Logger.warn { "Cast discovery did not stop: $error" }

    override fun onDiscoveryStarted(type: String) = Unit

    override fun onDiscoveryStopped(type: String) = Unit

    // Android refuses to stop a discovery that did not start.
    override fun close() {
        if (closed) return
        closed = true
        network.stopServiceDiscovery(this)
    }

    private fun report(change: () -> Unit) {
        main.post {
            if (closed) return@post
            change()
            onChange(devices.values.sortedBy { it.name })
        }
    }

    // Its replacement needs Android 14. Older versions resolve one service at a time and refuse the others meanwhile.
    @Suppress("DEPRECATION")
    private fun resolve(service: NsdServiceInfo): Unit =
        network.resolveService(
            service,
            object : NsdManager.ResolveListener {
                override fun onServiceResolved(resolved: NsdServiceInfo) = report { devices[service.serviceName] = resolved.device() }

                override fun onResolveFailed(failed: NsdServiceInfo, error: Int) {
                    if (error == NsdManager.FAILURE_ALREADY_ACTIVE)
                        main.postDelayed({ if (!closed) resolve(service) }, RESOLVE_AGAIN_MILLISECONDS)
                    else Logger.warn { "A Cast device has no address: $error" }
                }
            },
        )

    @Suppress("DEPRECATION")
    private fun NsdServiceInfo.device(): CastDevice {
        fun text(key: String) = attributes[key]?.decodeToString()
        // The relay's links need an address without a network interface in it, which an IPv6 one can have.
        val address =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) hostAddresses.firstOrNull { it is Inet4Address } ?: host else host
        return CastDevice(
            name = text("fn") ?: serviceName,
            address = InetSocketAddress(address, port),
            hasScreen = (text("ca")?.toIntOrNull() ?: 0) and HAS_SCREEN != 0,
            codec = codecs[text("md")] ?: PictureCodec.H264,
        )
    }
}
