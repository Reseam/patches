// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.phoenix

import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.NativeAbi
import app.reseam.patch.Type
import app.reseam.patch.before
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
            launchClientNamed.before { whenNull(param(0)) { param(0).assign(string("phoenix")) } }
        }
    }
}

// The evaluator is the second function referencing the string. It returns its enum through x8, so
// the bytes store the granted variant instead of using alwaysReturn.
private val appAccessCheck = nativeFunction("phoenixAccessEvaluator") {
    library("liblibdiscord_wasm_host.so")
    abi(NativeAbi.ARM64_V8A)
    referencesString("2026-11-phoenix-app-access")
    nth(1)
}

private val launchClientGate = method("launchClientGate") {
    inClass(klass("com.discord.phoenix_launch.PhoenixLaunch"))
    strings("launch_client", "Phoenix didn't stay up for 3 launches; launching React Native")
}

// Only an unset choice becomes Phoenix: the crash fallback and Discord's own switch store a name.
private val launchClientNamed = method("launchClientNamed") {
    calledBy(launchClientGate)
    params(Type.String)
}
