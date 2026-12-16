// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.universal

import app.reseam.patch.OptionPreset
import app.reseam.patch.PatchRuntime
import app.reseam.patch.XmlElement
import app.reseam.patch.className
import app.reseam.patch.patch
import app.reseam.universal.permissions.bindings.SpoofedContent
import app.reseam.universal.permissions.bindings.SpoofedPermissions
import app.reseam.universal.permissions.bindings.SpoofedProviders
import app.reseam.universal.permissions.bindings.StandInProvider

val spoofPermissions = patch(UniversalPatchStrings.spoofPermissions) {
    description(UniversalPatchStrings.spoofPermissionsDescription)

    val permissionsOption = stringListOption(
        "permissions",
        title = UniversalPatchStrings.spoofPermissionsPermissions,
        description = UniversalPatchStrings.spoofPermissionsPermissionsDescription,
        required = true,
        presets = listOf(
            OptionPreset(UniversalPatchStrings.spoofPermissionsContacts, CONTACT_PERMISSIONS),
            OptionPreset(UniversalPatchStrings.spoofPermissionsCallLog, CALL_LOG_PERMISSIONS),
            OptionPreset(UniversalPatchStrings.spoofPermissionsSms, SMS_PERMISSIONS),
            OptionPreset(UniversalPatchStrings.spoofPermissionsPhone, PHONE_PERMISSIONS),
            OptionPreset(UniversalPatchStrings.spoofPermissionsLocation, LOCATION_PERMISSIONS),
            OptionPreset(UniversalPatchStrings.spoofPermissionsCameraAndMicrophone, CAMERA_PERMISSIONS + MICROPHONE_PERMISSIONS),
            OptionPreset(UniversalPatchStrings.spoofPermissionsEveryPermission, listOf(EVERY_PERMISSION)),
        ),
    )
    val contactsOption = stringListOption(
        "contacts",
        title = UniversalPatchStrings.spoofPermissionsDummyContacts,
        description = UniversalPatchStrings.spoofPermissionsDummyContactsDescription,
        default = emptyList(),
    )
    val callsOption = stringListOption(
        "calls",
        title = UniversalPatchStrings.spoofPermissionsDummyCalls,
        description = UniversalPatchStrings.spoofPermissionsDummyCallsDescription,
        default = emptyList(),
    )

    execute {
        val chosen = options[permissionsOption].map(::permissionName).filter(String::isNotEmpty).toSet()
        if (chosen.isEmpty()) error("Choose at least one permission to spoof")

        val every = if (EVERY_PERMISSION in chosen) SUPPORTED_PERMISSIONS.intersect(requestedPermissions()) else emptySet()
        val spoofed = chosen - EVERY_PERMISSION + every
        if (spoofed.isEmpty()) error("The app requests none of the permissions this patch spoofs")
        fun spoofsAny(group: List<String>) = group.any(spoofed::contains)

        // Without the request, Android never grants a spoofed permission, so no platform path reaches its real data.
        val removed = removeRequests(spoofed)
        SpoofedPermissions.spoofedPermissions.implement { returnValue(string(spoofed.joinToString("\n"))) }
        SpoofedPermissions.removedPermissions.implement { returnValue(string(removed.joinToString("\n"))) }
        SpoofedContent.dummyContacts.implement { returnValue(string(options[contactsOption].joinToString("\n"))) }
        SpoofedContent.dummyCalls.implement { returnValue(string(options[callsOption].joinToString("\n"))) }
        SpoofedContent.standInTime.implement { returnValue(long(System.currentTimeMillis())) }
        log.info("Permissions: the app sees ${spoofed.joinToString()} as granted; the manifest no longer requests ${removed.joinToString()}.")

        log.info("Permissions: ${bytecode.redirectPermissionChecks()} permission checks and requests report spoofed permissions granted.")
        log.info("Permissions: ${redirectPermissionResults()} permission result handlers see spoofed permissions granted.")
        log.info("Permissions: ${listRemovedPermissions()} reads of requested permissions list the removed ones as granted.")
        log.info("Permissions: ${bytecode.redirectSpecialAccess(spoofed)} special access calls report spoofed access granted.")

        SpoofedProviders.providerAuthority.implement { returnValue(string(standInAuthority())) }
        if (spoofsAny(PROVIDER_PERMISSIONS)) {
            addStandInProvider()
            log.info("Permissions: ${bytecode.redirectContent()} content provider calls use stand-in data for spoofed permissions.")
            log.info("Permissions: ${redirectPlatformQueries()} platform loader and query calls use stand-in data for spoofed permissions.")
        }
        if (spoofsAny(TELEPHONY_PERMISSIONS))
            log.info("Permissions: ${bytecode.redirectTelephony()} telephony calls use stand-in data for spoofed permissions.")
        if (spoofsAny(PHONE_PERMISSIONS + SMS_PERMISSIONS))
            log.info("Permissions: ${bytecode.redirectTelecom(spoofed)} calls, messages and SIM details use stand-ins for spoofed permissions.")
        if (spoofsAny(LOCATION_PERMISSIONS))
            log.info("Permissions: ${bytecode.redirectLocation()} location calls get no location for spoofed permissions.")
        if (spoofsAny(CAMERA_PERMISSIONS + MICROPHONE_PERMISSIONS))
            log.info("Permissions: ${bytecode.redirectHardware(spoofed)} camera and microphone calls stay closed for spoofed permissions.")
        log.info("Permissions: ${allowSpecialUseServices(spoofed)} foreground services and their starts fall back to special use for spoofed permissions.")
    }
}

/** Calls [action] with each permission request in the app's manifests and the permission it names. */
private fun PatchRuntime.forEachRequest(action: (request: XmlElement, permission: String) -> Unit) {
    for (name in manifest.components()) manifest.component(name).edit {
        for (request in findByTag("uses-permission") + findByTag("uses-permission-sdk-23"))
            request["android:name"]?.let { action(request, it) }
    }
}

internal fun PatchRuntime.requestedPermissions(): Set<String> =
    buildSet { forEachRequest { _, permission -> add(permission) } }

/** Takes the requests for [spoofed] permissions out of the manifests; returns the permissions they named. */
private fun PatchRuntime.removeRequests(spoofed: Set<String>): Set<String> = buildSet {
    forEachRequest { request, permission ->
        if (permission !in spoofed) return@forEachRequest
        request.remove()
        add(permission)
    }
}

private fun PatchRuntime.standInAuthority() = "${requireNotNull(manifest.packageName) { "The manifest names no package" }}.reseam.permissions"

/** Declares the provider that answers for spoofed providers when the app hands their URIs to platform code. */
private fun PatchRuntime.addStandInProvider() {
    val authority = standInAuthority()
    manifest.edit {
        val application = findByTag("application").firstOrNull() ?: error("The manifest has no application element")
        application.appendChild(
            createElement("provider").apply {
                this["android:name"] = className(StandInProvider.descriptor)
                this["android:authorities"] = authority
                this["android:exported"] = "false"
            },
        )
    }
}
