// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.coexist

import app.reseam.patch.patch
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK

// Meta's apps declare these too; Android refuses a second app declaring them with another signature.
private val SHARED_PERMISSIONS = mapOf(
    "com.facebook.permission.prod.FB_APP_COMMUNICATION" to "FB_APP_COMMUNICATION",
    "com.facebook.receiver.permission.ACCESS" to "RECEIVER_ACCESS",
)
private val PERMISSION_ATTRIBUTES = listOf("android:name", "android:permission", "android:readPermission", "android:writePermission")

val installBesideMetaApps = patch(FacebookPatchStrings.installBesideMetaApps) {
    description(FacebookPatchStrings.installBesideMetaAppsDescription)
    compatibleWith(FACEBOOK)

    execute {
        val packageName = checkNotNull(manifest.packageName)
        SHARED_PERMISSIONS.forEach { (shared, suffix) ->
            val own = "$packageName.reseam.$suffix"
            manifest.edit {
                PERMISSION_ATTRIBUTES.forEach { attribute -> findByAttribute(attribute, shared).forEach { it[attribute] = own } }
            }
            bytecode.replaceAllStrings(shared, own)
        }
    }
}
