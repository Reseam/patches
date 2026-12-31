// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.gmscore.bindings.GmsCoreMissingActivity
import app.reseam.gmscore.bindings.GmsCoreSupport
import app.reseam.gmscore.bindings.Packages
import app.reseam.gmscore.bindings.PlayServicesProvider
import app.reseam.gmscore.bindings.SignInChoiceActivity
import app.reseam.gmscore.settings.GmsCoreSettings
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.patch.CodeScope
import app.reseam.patch.CompatiblePackage
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ReseamPatch
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.className
import app.reseam.patch.patch
import app.reseam.patch.settings.SettingsHost
import app.reseam.patch.settings.SettingsPage
import app.reseam.patch.settings.section
import app.reseam.patches.bundle.queryPackage

/**
 * [signature] is the SHA-1 of the certificate Google's servers know the app by. [settings] starts
 * the app runtime and ships [GmsCoreStrings], which the startup check's dialogs read.
 * [settingsPage] holds the choice between GmsCore and Google Play services, for hosts with pages.
 * [availabilityCheck] replaces the default target for apps whose optimizer moved its key string out of it.
 * [activity] reads the activity when [mainActivityOnCreate] runs on an object that only holds it.
 */
fun gmsCoreSupportFor(
    app: CompatiblePackage,
    settings: SettingsHost,
    signature: String,
    defaultPackageName: String,
    mainActivityOnCreate: MethodTarget,
    settingsPage: SettingsPage? = null,
    enabledByDefault: Boolean = true,
    availabilityCheck: MethodTarget = playServicesAvailability,
    activity: CodeScope.() -> ValueRef = { thisObject },
    extra: PatchRuntime.() -> Unit = {},
): ReseamPatch = patch(GmsCorePatchStrings.gmsCoreSupport) {
    description(GmsCorePatchStrings.gmsCoreSupportDescription)
    compatibleWith(app)
    dependsOn(settings)
    enabledByDefault(enabledByDefault)
    settings(
        settings,
        settingsPage?.let { section(it, GmsCoreStrings.sectionGoogleAccount, GmsCoreSettings.googleSignIn) }
            ?: section(GmsCoreStrings.sectionGoogleAccount, GmsCoreSettings.googleSignIn),
    )
    val vendorGroupId = stringOption(
        "gmsCoreVendorGroupId",
        title = GmsCorePatchStrings.gmsCoreSupportGmsCoreVendorGroupId,
        description = GmsCorePatchStrings.gmsCoreSupportGmsCoreVendorGroupIdDescription,
        default = "app.reseam",
        required = true,
    )
    val packageName = stringOption(
        "packageName",
        title = GmsCorePatchStrings.gmsCoreSupportPackageName,
        description = GmsCorePatchStrings.gmsCoreSupportPackageNameDescription,
        default = defaultPackageName,
        required = true,
    )

    execute {
        val vendor = options[vendorGroupId]
        val newPackage = options[packageName]
        val originalPackage = app.name

        val names = GmsCoreNames(vendor, newPackage, originalPackage)

        // The platform refuses a split set whose APKs disagree on the package name, so this lands
        // in every component's manifest, not the base alone.
        for (component in manifest.components()) {
            manifest.component(component).edit {
                root["package"] = newPackage
                names.rewrite(root)
            }
        }

        // The app looks up its own resources by name under the installed package name, so the
        // resource table is renamed with the manifest; otherwise its icons resolve to nothing.
        resources.components().forEach { resources.component(it).setPackageName(newPackage) }

        // Who serves Play services is chosen when the app starts, so only the app's own names move here.
        val (servedNames, ownNames) = names.constants.partition(names::isPlayServicesName)
        val count = ownNames.sumOf { old -> names.rename(old)?.let { bytecode.replaceAllStrings(old, it) } ?: 0 }
        log.info("Rewrote $count constants across ${ownNames.size} package, permission and authority names")

        // An authority also appears inside the content:// URI built around it, which a whole-string
        // replace cannot reach.
        val servedUris = mutableSetOf<String>()
        val uris = bytecode.replaceStringsStartingWith("content://") { uri ->
            if (names.isPlayServicesUri(uri)) {
                servedUris += uri
                null
            } else {
                names.renameUri(uri)
            }
        }
        log.info("Rewrote $uris content:// URIs")

        Packages.vendorGroupId.implement { returnValue(string(vendor)) }
        Packages.originalPackageName.implement { returnValue(string(originalPackage)) }
        Packages.isKnownToKeyring.implement { returnValue(bool(newPackage == defaultPackageName)) }

        pointAtGmsCore(vendor, originalPackage, signature)
        playServicesSignIn(servedNames, servedUris, names.playServicesPermissions, newPackage)
        receivePushMessages(names)
        if (newPackage == defaultPackageName) keyringSetup(newPackage)
        replaceAppLogins(newPackage)
        // Play services checks stop reporting it missing only while GmsCore stands in for it.
        playServicesChecks.forEach { before { whenTrue(PlayServicesProvider.usesGmsCore()) { returnVoid() } } }
        PlayServicesProvider.playServicesStatus.implement {
            // An instance check is GoogleApiAvailabilityLight's, which has a public constructor.
            returnValue(
                if (availabilityCheck.method.isStatic) call(availabilityCheck, param(0), int(0))
                else newInstance(availabilityCheck.owner).call(availabilityCheck, param(0), int(0)),
            )
        }
        availabilityCheck.before { whenTrue(PlayServicesProvider.usesGmsCore()) { returnValue(int(0)) } }
        mainActivityOnCreate.after { GmsCoreSupport.check(activity()) }
        manifest.addActivity(className(SignInChoiceActivity.descriptor)) {
            this["android:theme"] = "@android:style/Theme.Translucent.NoTitleBar"
        }
        // An empty affinity puts the dialog in its own task, out of reach of the app closing its own.
        manifest.addActivity(className(GmsCoreMissingActivity.descriptor)) {
            this["android:theme"] = "@android:style/Theme.Translucent.NoTitleBar"
            this["android:taskAffinity"] = ""
            this["android:excludeFromRecents"] = "true"
        }

        extra()
    }
}

private fun PatchRuntime.pointAtGmsCore(vendor: String, originalPackage: String, signature: String) {
    manifest.edit {
        val gmsCore = "$vendor.android.gms"
        queryPackage(gmsCore)

        // GmsCore signs in as the app Google knows, not as the renamed clone.
        val application = application()
        for ((name, value) in listOf(
            "$gmsCore.SPOOFED_PACKAGE_NAME" to originalPackage,
            "$gmsCore.SPOOFED_PACKAGE_SIGNATURE" to signature,
        )) {
            application.appendChild(
                createElement("meta-data").apply {
                    this["android:name"] = name
                    this["android:value"] = value
                },
            )
        }
    }
}
