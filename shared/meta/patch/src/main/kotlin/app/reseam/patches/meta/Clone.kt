// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.meta

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.PatchBuilder
import app.reseam.patch.ReseamPatch
import app.reseam.patch.patch
import app.reseam.patch.resourceRef
import app.reseam.patch.settings.StringRef

class CloneStrings(
    val name: StringRef,
    val description: StringRef,
    val packageName: StringRef,
    val packageNameDescription: StringRef,
    val appName: StringRef,
    val appNameDescription: StringRef,
)

/** Installs [app] next to the original under another package name. [vendorPrefix] starts Meta's own authorities, like `com.instagram.`. */
fun cloneFor(
    app: CompatiblePackage,
    vendorPrefix: String,
    strings: CloneStrings,
    defaultPackage: String,
    defaultName: String,
    setup: PatchBuilder.() -> Unit = {},
): ReseamPatch = patch(strings.name) {
    description(strings.description)
    compatibleWith(app)
    setup()
    val packageName = stringOption(
        "packageName",
        title = strings.packageName,
        description = strings.packageNameDescription,
        default = defaultPackage,
    )
    val appName = stringOption(
        "appName",
        title = strings.appName,
        description = strings.appNameDescription,
        default = defaultName,
    )

    execute {
        val originalPackage = app.name
        val newPackage = options[packageName]
        val newName = options[appName]

        // Every provider authority must be unique on the device, so all of them move under the
        // clone package. The ones code refers to by literal are re-pointed in bytecode below.
        val authorityRenames = mutableMapOf<String, String>()
        var appLabelResId: UInt? = null

        // The platform refuses a split set whose APKs disagree on the package name, so the
        // rename lands in every component's manifest, not the base alone.
        for (component in manifest.components()) {
            manifest.component(component).edit {
                root["package"] = newPackage

                findByTag("application").firstOrNull()?.get("android:label")?.let(::resourceRef)?.let { appLabelResId = it }

                findByTag("provider").forEach { provider ->
                    val authorities = provider["android:authorities"] ?: return@forEach
                    provider["android:authorities"] = authorities.split(";").joinToString(";") { single ->
                        when {
                            single.isEmpty() -> single
                            originalPackage in single ->
                                single.replace(originalPackage, newPackage).also { if (single != originalPackage) authorityRenames[single] = it }
                            single.startsWith(vendorPrefix) ->
                                ("$newPackage." + single.removePrefix(vendorPrefix)).also { authorityRenames[single] = it }
                            else -> "$newPackage.$single".also { authorityRenames[single] = it }
                        }
                    }
                }

                for (tag in listOf("permission", "uses-permission")) {
                    findByTag(tag).forEach { element ->
                        val name = element["android:name"] ?: return@forEach
                        if (originalPackage in name) element["android:name"] = name.replace(originalPackage, newPackage)
                    }
                }
            }
        }

        // Meta strips resource key names, so the label is renamed through the resource id
        // the manifest carries rather than by name.
        val labelId = appLabelResId
        val poolIndex = labelId?.let { resources.poolAdd(newName) }
        when {
            labelId == null -> log.warn("Could not resolve app label resource ID from manifest")
            poolIndex == null -> log.warn("Could not add app name to resource string pool")
            else -> resources.replaceEntry(labelId, poolIndex)
        }

        val replaced = bytecode.replaceAllStrings(originalPackage, newPackage)
        log.info("Replaced $replaced package name references in bytecode")

        // Runs after the package pass: the new authorities contain the package name and would
        // otherwise be rewritten twice.
        authorityRenames.forEach { (old, new) ->
            val count = bytecode.replaceAllStrings(old, new)
            log.info("Renamed provider authority '$old' -> '$new' ($count bytecode refs)")
        }
        // Without this the clone reads the original app's providers, such as its logged-in user.
        val uris = bytecode.replaceStringsStartingWith("content://") { uri ->
            val authority = uri.removePrefix("content://").substringBefore('/')
            authorityRenames[authority]?.let { uri.replaceFirst(authority, it) }
        }
        log.info("Renamed $uris content:// URIs")
    }
}
