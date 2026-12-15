// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedLocation")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.app.PendingIntent
import android.location.GnssStatus
import android.location.GpsStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import app.reseam.runtime.Export
import java.util.concurrent.Executor
import java.util.function.Consumer

/** A spoofed location permission gives the app no location: it never gets a fix. */
private fun locationStandIn() = usesStandIn(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

@Export
fun getLastKnownLocation(manager: LocationManager, provider: String): Location? =
    if (locationStandIn()) null else manager.getLastKnownLocation(provider)

@Export
fun getCurrentLocation(manager: LocationManager, provider: String, signal: CancellationSignal?, executor: Executor, consumer: Consumer<Location?>) {
    if (!locationStandIn()) return manager.getCurrentLocation(provider, signal, executor, consumer)
    executor.execute { consumer.accept(null) }
}

@Export(name = "getCurrentLocationFor")
fun getCurrentLocation(manager: LocationManager, provider: String, request: LocationRequest, signal: CancellationSignal?, executor: Executor, consumer: Consumer<Location?>) {
    if (!locationStandIn()) return manager.getCurrentLocation(provider, request, signal, executor, consumer)
    executor.execute { consumer.accept(null) }
}

@Export
fun requestLocationUpdates(manager: LocationManager, provider: String, minTime: Long, minDistance: Float, listener: LocationListener) {
    if (!locationStandIn()) manager.requestLocationUpdates(provider, minTime, minDistance, listener)
}

@Export(name = "requestLocationUpdatesOn")
fun requestLocationUpdates(manager: LocationManager, provider: String, minTime: Long, minDistance: Float, listener: LocationListener, looper: Looper?) {
    if (!locationStandIn()) manager.requestLocationUpdates(provider, minTime, minDistance, listener, looper)
}

@Export(name = "requestLocationUpdatesWith")
fun requestLocationUpdates(manager: LocationManager, provider: String, minTime: Long, minDistance: Float, executor: Executor, listener: LocationListener) {
    if (!locationStandIn()) manager.requestLocationUpdates(provider, minTime, minDistance, executor, listener)
}

@Export(name = "requestLocationUpdatesTo")
fun requestLocationUpdates(manager: LocationManager, provider: String, minTime: Long, minDistance: Float, intent: PendingIntent) {
    if (!locationStandIn()) manager.requestLocationUpdates(provider, minTime, minDistance, intent)
}

@Export(name = "requestLocationUpdatesFor")
fun requestLocationUpdates(manager: LocationManager, provider: String, request: LocationRequest, executor: Executor, listener: LocationListener) {
    if (!locationStandIn()) manager.requestLocationUpdates(provider, request, executor, listener)
}

@Export(name = "requestLocationUpdatesForTo")
fun requestLocationUpdates(manager: LocationManager, provider: String, request: LocationRequest, intent: PendingIntent) {
    if (!locationStandIn()) manager.requestLocationUpdates(provider, request, intent)
}

@Export
fun requestSingleUpdate(manager: LocationManager, provider: String, listener: LocationListener, looper: Looper?) {
    if (!locationStandIn()) manager.requestSingleUpdate(provider, listener, looper)
}

@Export(name = "requestSingleUpdateTo")
fun requestSingleUpdate(manager: LocationManager, provider: String, intent: PendingIntent) {
    if (!locationStandIn()) manager.requestSingleUpdate(provider, intent)
}

@Export
fun registerGnssStatusCallback(manager: LocationManager, callback: GnssStatus.Callback, handler: Handler?): Boolean =
    !locationStandIn() && manager.registerGnssStatusCallback(callback, handler)

@Export(name = "registerGnssStatusCallbackWith")
fun registerGnssStatusCallback(manager: LocationManager, executor: Executor, callback: GnssStatus.Callback): Boolean =
    !locationStandIn() && manager.registerGnssStatusCallback(executor, callback)

@Export
fun addGpsStatusListener(manager: LocationManager, listener: GpsStatus.Listener): Boolean =
    !locationStandIn() && manager.addGpsStatusListener(listener)
