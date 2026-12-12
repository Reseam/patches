// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.phoenix

import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.NativeAbi
import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.nativeFunction
import app.reseam.patch.patch
import app.reseam.patch.replaceBytes
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings

val grantPhoenixAccess = patch(DiscordPatchStrings.grantPhoenixAccess) {
    description(DiscordPatchStrings.grantPhoenixAccessDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixMotionValues)

    execute {
        appAccessCheck.replaceBytes(
            0uL,
            byteArrayOf(
                0x49, 0x00, 0x80.toByte(), 0x52, // mov w9, #2
                0x09, 0x01, 0x00, 0x39, // strb w9, [x8]
                0x1f, 0x05, 0x00, 0xf9.toByte(), // str xzr, [x8, #8]
                0xc0.toByte(), 0x03, 0x5f, 0xd6.toByte(), // ret
            ),
        )
    }
}

val defaultToPhoenix = patch(DiscordPatchStrings.defaultToPhoenix) {
    description(DiscordPatchStrings.defaultToPhoenixDescription)
    compatibleWith(DISCORD)
    dependsOn(grantPhoenixAccess)
    settings(discordSettings, section(DiscordStrings.sectionDeveloper, DiscordSettings.defaultToPhoenix))

    execute {
        gate(DiscordSettings.defaultToPhoenix) {
            launchDecision.alwaysReturn(true)
        }
    }
}

// The evaluator is the third function referencing the string, after an exposure helper and a boolean
// check. It returns its enum through x8, so the bytes store the granted variant instead of using alwaysReturn.
private val appAccessCheck = nativeFunction("phoenixAccessEvaluator") {
    library("liblibdiscord_wasm_host.so")
    abi(NativeAbi.ARM64_V8A)
    referencesString("2026-11-phoenix-app-access")
    nth(2)
}

// Decides whether this launch runs Phoenix: it needs the stored launch_client to name Phoenix and
// fewer than three unhealthy launches. The counter only clears on a healthy Phoenix launch, so once
// React Native is forced, by a stored choice or three crash fallbacks, the toggle alone never brings
// Phoenix back. Forcing it makes the toggle the real switch; the launch still falls back to React
// Native when Phoenix fails to start.
private val launchDecision = method("launchDecision") {
    inClass(klass("com.discord.phoenix_launch.PhoenixLaunch"))
    strings("launch_client", "Phoenix didn't stay up for 3 launches; launching React Native")
}
