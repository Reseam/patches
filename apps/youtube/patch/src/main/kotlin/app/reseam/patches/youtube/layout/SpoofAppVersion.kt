// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.settings.valueOf
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.ClientContextEndpoint
import app.reseam.patches.youtube.internal.clientContextHook
import app.reseam.patches.youtube.internal.configEndpoint
import app.reseam.patches.youtube.internal.overrideClientContextAppVersion
import app.reseam.youtube.settings.AdvancedSettings
import app.reseam.youtube.settings.YouTubeStrings

val spoofAppVersion = patch(YouTubePatchStrings.spoofAppVersion) {
    description(YouTubePatchStrings.spoofAppVersionDescription)
    compatibleWith(YOUTUBE)
    dependsOn(clientContextHook)
    settings(
        youTubeSettings,
        section(YouTubeSettingsPages.Advanced, YouTubeStrings.sectionAppVersion, AdvancedSettings.spoofAppVersion, AdvancedSettings.spoofAppVersionTarget),
    )

    execute {
        val target = AdvancedSettings.spoofAppVersionTarget
        gate(AdvancedSettings.spoofAppVersion) {
            appVersionName.after {
                capture("appVersionName").assign(valueOf(target))
            }
        }
        // The app cannot draw the Shorts overlay of an old version, and needs the flags of its own.
        listOf(ClientContextEndpoint.REEL, ClientContextEndpoint.CONFIG).forEach { endpoint ->
            overrideClientContextAppVersion(endpoint, AdvancedSettings.spoofAppVersion, checkNotNull(manifest.versionName))
        }
        // Any other response can bring the config of the old version, which would stay after the setting is off.
        storeConfig.before {
            whenEnabled(AdvancedSettings.spoofAppVersion) {
                whenInstanceOf(param(0), configEndpoint.owner) {} otherwise { returnVoid() }
            }
        }
    }
}

// Every response passes here with the request it answers.
private val storeConfig = method("store config") {
    inClass(klass("config store") { strings("cg.pb.new") })
    paramCount(3)
    param(2, configEndpoint.parameterTypes[1])
    returns(Type.Void)
}

// The app reads its own version once, caches it, and reports that copy everywhere.
val appVersionSource = method("appVersionSource") {
    strings("pref_override_build_version_name")
    returns(Type.String)
    params(Type.Context)
}

// The field is read twice: once to null-check it, then into the register that is returned.
val appVersionName = appVersionSource
    .point { field { owner("android.content.pm.PackageInfo"); name("versionName") } }
    .next { field { owner("android.content.pm.PackageInfo"); name("versionName") } }
    .captureAs("appVersionName", Type.String)
