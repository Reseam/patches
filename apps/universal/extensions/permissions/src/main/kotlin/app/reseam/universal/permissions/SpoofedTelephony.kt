// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedTelephony")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.ANSWER_PHONE_CALLS
import android.Manifest.permission.CALL_PHONE
import android.Manifest.permission.READ_PHONE_NUMBERS
import android.Manifest.permission.READ_PHONE_STATE
import android.Manifest.permission.READ_SMS
import android.Manifest.permission.SEND_SMS
import android.app.PendingIntent
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.CellInfo
import android.telephony.CellLocation
import android.telephony.PhoneStateListener
import android.telephony.ServiceState
import android.telephony.SmsManager
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import app.reseam.runtime.Export
import java.util.concurrent.Executor

private fun phoneStateStandIn() = usesStandIn(READ_PHONE_STATE)

private fun phoneNumberStandIn() = usesStandIn(READ_PHONE_NUMBERS, READ_PHONE_STATE, READ_SMS)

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

@Export
fun getActiveSubscriptionInfoList(manager: SubscriptionManager): List<SubscriptionInfo>? =
    if (phoneStateStandIn()) emptyList() else manager.activeSubscriptionInfoList

@Export
fun getActiveSubscriptionInfoCount(manager: SubscriptionManager): Int =
    if (phoneStateStandIn()) 0 else manager.activeSubscriptionInfoCount

@Export
fun getActiveSubscriptionInfo(manager: SubscriptionManager, subscriptionId: Int): SubscriptionInfo? =
    if (phoneStateStandIn()) null else manager.getActiveSubscriptionInfo(subscriptionId)

@Export
fun getActiveSubscriptionInfoForSimSlotIndex(manager: SubscriptionManager, slotIndex: Int): SubscriptionInfo? =
    if (phoneStateStandIn()) null else manager.getActiveSubscriptionInfoForSimSlotIndex(slotIndex)

@Export
fun getPhoneNumber(manager: SubscriptionManager, subscriptionId: Int): String =
    if (phoneNumberStandIn()) "" else manager.getPhoneNumber(subscriptionId)

@Export
fun sendTextMessage(manager: SmsManager, destination: String, serviceCenter: String?, text: String, sent: PendingIntent?, delivered: PendingIntent?) {
    if (!usesStandIn(SEND_SMS)) manager.sendTextMessage(destination, serviceCenter, text, sent, delivered)
}

@Export
fun sendMultipartTextMessage(manager: SmsManager, destination: String, serviceCenter: String?, parts: ArrayList<String>, sent: ArrayList<PendingIntent>?, delivered: ArrayList<PendingIntent>?) {
    if (!usesStandIn(SEND_SMS)) manager.sendMultipartTextMessage(destination, serviceCenter, parts, sent, delivered)
}

@Export
fun sendDataMessage(manager: SmsManager, destination: String, serviceCenter: String?, port: Short, data: ByteArray, sent: PendingIntent?, delivered: PendingIntent?) {
    if (!usesStandIn(SEND_SMS)) manager.sendDataMessage(destination, serviceCenter, port, data, sent, delivered)
}

@Export
fun getCallCapablePhoneAccounts(manager: TelecomManager): List<PhoneAccountHandle> =
    if (phoneStateStandIn()) emptyList() else manager.callCapablePhoneAccounts

@Export
fun isInCall(manager: TelecomManager): Boolean = !phoneStateStandIn() && manager.isInCall

@Export
fun placeCall(manager: TelecomManager, address: Uri, extras: Bundle?) {
    if (!usesStandIn(CALL_PHONE)) manager.placeCall(address, extras)
}

@Export
fun endCall(manager: TelecomManager): Boolean = !usesStandIn(ANSWER_PHONE_CALLS) && manager.endCall()

@Export
fun acceptRingingCall(manager: TelecomManager) {
    if (!usesStandIn(ANSWER_PHONE_CALLS)) manager.acceptRingingCall()
}
