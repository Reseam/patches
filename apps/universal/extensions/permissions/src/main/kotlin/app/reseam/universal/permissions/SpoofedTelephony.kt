// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedTelephony")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.READ_PHONE_NUMBERS
import android.Manifest.permission.READ_PHONE_STATE
import android.Manifest.permission.READ_SMS
import android.telephony.CellInfo
import android.telephony.CellLocation
import android.telephony.PhoneStateListener
import android.telephony.ServiceState
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import app.reseam.runtime.Export
import java.util.concurrent.Executor

internal fun phoneStateStandIn() = usesStandIn(READ_PHONE_STATE)

internal fun phoneNumberStandIn() = usesStandIn(READ_PHONE_NUMBERS, READ_PHONE_STATE, READ_SMS)

private fun cellStandIn() = usesStandIn(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

/** Runs [real], or returns [standIn] when Android refuses a call the app was told it may make. */
private inline fun <T> orStandIn(standIn: T, vararg permissions: String, real: () -> T): T =
    try {
        real()
    } catch (refused: SecurityException) {
        if (permissions.none(::isSpoofed)) throw refused
        standIn
    }

@Export
fun getDeviceId(manager: TelephonyManager): String? = if (phoneStateStandIn()) null else manager.deviceId

@Export(name = "getDeviceIdOf")
fun getDeviceId(manager: TelephonyManager, slotIndex: Int): String? =
    if (phoneStateStandIn()) null else manager.getDeviceId(slotIndex)

@Export
fun getImei(manager: TelephonyManager): String? = if (phoneStateStandIn()) null else manager.imei

@Export(name = "getImeiOf")
fun getImei(manager: TelephonyManager, slotIndex: Int): String? = if (phoneStateStandIn()) null else manager.getImei(slotIndex)

@Export
fun getMeid(manager: TelephonyManager): String? = if (phoneStateStandIn()) null else manager.meid

@Export
fun getSubscriberId(manager: TelephonyManager): String? = if (phoneStateStandIn()) null else manager.subscriberId

@Export
fun getSimSerialNumber(manager: TelephonyManager): String? = if (phoneStateStandIn()) null else manager.simSerialNumber

@Export
fun getVoiceMailNumber(manager: TelephonyManager): String? = if (phoneStateStandIn()) null else manager.voiceMailNumber

@Export
fun getLine1Number(manager: TelephonyManager): String? = if (phoneNumberStandIn()) null else manager.line1Number

@Export
fun getCallState(manager: TelephonyManager): Int =
    if (phoneStateStandIn()) TelephonyManager.CALL_STATE_IDLE else manager.callState

@Export
fun getNetworkType(manager: TelephonyManager): Int =
    orStandIn(TelephonyManager.NETWORK_TYPE_UNKNOWN, READ_PHONE_STATE) { manager.networkType }

@Export
fun getDataNetworkType(manager: TelephonyManager): Int =
    orStandIn(TelephonyManager.NETWORK_TYPE_UNKNOWN, READ_PHONE_STATE) { manager.dataNetworkType }

@Export
fun getVoiceNetworkType(manager: TelephonyManager): Int =
    orStandIn(TelephonyManager.NETWORK_TYPE_UNKNOWN, READ_PHONE_STATE) { manager.voiceNetworkType }

@Export
fun getServiceState(manager: TelephonyManager): ServiceState? =
    orStandIn(null, READ_PHONE_STATE, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION) { manager.serviceState }

@Export
fun getAllCellInfo(manager: TelephonyManager): List<CellInfo>? = if (cellStandIn()) emptyList() else manager.allCellInfo

@Export
fun getCellLocation(manager: TelephonyManager): CellLocation? = if (cellStandIn()) null else manager.cellLocation

/** Events a phone state listener only gets with these permissions. */
private const val PHONE_STATE_EVENTS = PhoneStateListener.LISTEN_CALL_STATE or
    PhoneStateListener.LISTEN_CALL_FORWARDING_INDICATOR or
    PhoneStateListener.LISTEN_MESSAGE_WAITING_INDICATOR or
    PhoneStateListener.LISTEN_DISPLAY_INFO_CHANGED
private const val CELL_EVENTS = PhoneStateListener.LISTEN_CELL_LOCATION or PhoneStateListener.LISTEN_CELL_INFO

@Export
fun listen(manager: TelephonyManager, listener: PhoneStateListener, events: Int) {
    var allowed = events
    if (phoneStateStandIn()) allowed = allowed and PHONE_STATE_EVENTS.inv()
    if (cellStandIn()) allowed = allowed and CELL_EVENTS.inv()
    if (allowed == PhoneStateListener.LISTEN_NONE && events != PhoneStateListener.LISTEN_NONE) return
    orStandIn(Unit, READ_PHONE_STATE, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION) { manager.listen(listener, allowed) }
}

@Export
fun registerTelephonyCallback(manager: TelephonyManager, executor: Executor, callback: TelephonyCallback) =
    orStandIn(Unit, READ_PHONE_STATE, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION) {
        manager.registerTelephonyCallback(executor, callback)
    }

/** A cell update without the location: no cells. */
@Export
fun requestCellInfoUpdate(manager: TelephonyManager, executor: Executor, callback: TelephonyManager.CellInfoCallback) {
    if (!cellStandIn()) return manager.requestCellInfoUpdate(executor, callback)
    executor.execute { callback.onCellInfo(emptyList()) }
}
