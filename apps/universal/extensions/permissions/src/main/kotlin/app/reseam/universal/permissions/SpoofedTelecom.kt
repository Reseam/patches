// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedTelecom")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.Manifest.permission.ANSWER_PHONE_CALLS
import android.Manifest.permission.CALL_PHONE
import android.Manifest.permission.SEND_SMS
import android.app.PendingIntent
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SmsManager
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import app.reseam.runtime.Export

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
