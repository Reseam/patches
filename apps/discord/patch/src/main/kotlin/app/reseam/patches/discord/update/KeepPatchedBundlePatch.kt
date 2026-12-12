// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.update

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD

val keepPatchedBundle = patch(DiscordPatchStrings.keepPatchedBundle) {
    description(DiscordPatchStrings.keepPatchedBundleDescription)
    compatibleWith(DISCORD)
    dependsOn(stableVersionCode)

    execute {
        otaBundleLookup.alwaysReturnNull()
        otaUpdateCheck.alwaysReturnNull()
        checkForUpdateAndReload.alwaysReturn()
    }
}

private val otaBundleLookup = method("otaBundleLookup") {
    strings("key_android_js_bundle", "key_android_js_bundle_release_name", "ota_version")
    paramCount(0)
}

private val otaUpdateCheck = method("otaUpdateCheck") {
    inClass(klass(otaBundleLookup.owner))
    returns("java.util.concurrent.Future")
}

// Its spinner waits for the update check, which no longer runs.
private val checkForUpdateAndReload =
    klass("com.discord.bundle_updater.BundleUpdaterManager").method("checkForUpdateAndReload") {
        params()
        returns(Type.Void)
    }
