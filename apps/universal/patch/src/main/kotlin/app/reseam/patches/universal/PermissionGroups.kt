// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

internal const val EVERY_PERMISSION = "*"

internal fun permissions(vararg names: String) = names.map(::permission)

internal fun permission(name: String) = "android.permission.$name"

internal val CONTACT_PERMISSIONS = permissions("READ_CONTACTS", "WRITE_CONTACTS")
internal val CALL_LOG_PERMISSIONS = permissions("READ_CALL_LOG", "WRITE_CALL_LOG")
internal val SMS_PERMISSIONS = permissions("READ_SMS", "SEND_SMS", "RECEIVE_SMS", "RECEIVE_MMS")
internal val PHONE_PERMISSIONS = permissions("READ_PHONE_STATE", "READ_PHONE_NUMBERS", "CALL_PHONE", "ANSWER_PHONE_CALLS")
internal val LOCATION_PERMISSIONS = permissions("ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "ACCESS_BACKGROUND_LOCATION")
internal val CALENDAR_PERMISSIONS = permissions("READ_CALENDAR", "WRITE_CALENDAR")
internal val CAMERA_PERMISSIONS = permissions("CAMERA")
internal val MICROPHONE_PERMISSIONS = permissions("RECORD_AUDIO")

/** The permissions whose data comes from content providers. */
internal val PROVIDER_PERMISSIONS = CONTACT_PERMISSIONS + CALL_LOG_PERMISSIONS + SMS_PERMISSIONS + CALENDAR_PERMISSIONS + permissions("WRITE_SMS", "READ_VOICEMAIL", "ADD_VOICEMAIL")
internal val TELEPHONY_PERMISSIONS = PHONE_PERMISSIONS + LOCATION_PERMISSIONS + permissions("READ_SMS")

/**
 * What [EVERY_PERMISSION] spoofs: the permissions the patch gives stand-in data for. Others, such as notifications
 * or Bluetooth, only cost the app features or crash it when Android refuses what the app was told it may do.
 */
internal val SUPPORTED_PERMISSIONS = (CONTACT_PERMISSIONS + CALL_LOG_PERMISSIONS + SMS_PERMISSIONS + PHONE_PERMISSIONS + LOCATION_PERMISSIONS + CALENDAR_PERMISSIONS + CAMERA_PERMISSIONS + MICROPHONE_PERMISSIONS).toSet()

/** `READ_CONTACTS` is short for `android.permission.READ_CONTACTS`; other names stay as they are. */
internal fun permissionName(entry: String): String {
    val name = entry.trim()
    return if (name.isEmpty() || name == EVERY_PERMISSION || '.' in name) name else permission(name)
}
