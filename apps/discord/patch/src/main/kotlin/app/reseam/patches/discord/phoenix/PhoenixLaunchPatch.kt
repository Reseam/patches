// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.phoenix

import app.reseam.discord.phoenix.features.bindings.CrashGuard
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.NativeAbi
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.nativeFunction
import app.reseam.patch.patch
import app.reseam.patch.replaceBytes
import app.reseam.patch.settings.section
import app.reseam.patch.settings.valueOf
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings

val grantPhoenixAccess = patch(DiscordPatchStrings.grantPhoenixAccess) {
    description(DiscordPatchStrings.grantPhoenixAccessDescription)
    compatibleWith(DISCORD)
    dependsOn(phoenixMotionValues)

    execute {
        appAccessCheckArm64.replaceBytes(
            0uL,
            byteArrayOf(
                0x49, 0x00, 0x80.toByte(), 0x52, // mov w9, #2
                0x09, 0x01, 0x00, 0x39, // strb w9, [x8]
                0x1f, 0x05, 0x00, 0xf9.toByte(), // str xzr, [x8, #8]
                0xc0.toByte(), 0x03, 0x5f, 0xd6.toByte(), // ret
            ),
        )
        appAccessCheckArm32.replaceBytes(
            0uL,
            byteArrayOf(
                0x00, 0x21, // movs r1, #0
                0x02, 0x22, // movs r2, #2
                0xc0.toByte(), 0xe9.toByte(), 0x02, 0x11, // strd r1, r1, [r0, #8]
                0x02, 0x70, // strb r2, [r0]
                0x70, 0x47, // bx lr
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
        appEntry { CrashGuard.leavePhoenixAfterCrashes() }
        launchClient.before {
            whenTrue(valueOf(DiscordSettings.defaultToPhoenix)) { returnValue(string("phoenix")) }
            returnValue(string("legacy"))
        }
    }
}

// The evaluator writes its verdict and when it ends to a result pointer. The edits write what it does for
// Discord's staff, and the patterns are where it does.
private val appAccessCheckArm64 = appAccessCheck(NativeAbi.ARM64_V8A, "48 00 80 52 7f 06 00 f9 68 02 00 39")

private val appAccessCheckArm32 = appAccessCheck(NativeAbi.ARMEABI_V7A, "00 20 ?? e9 02 00 02 20 ?? f8 00 00")

private fun appAccessCheck(copy: NativeAbi, staffVerdict: String) = nativeFunction("phoenixAccessEvaluator") {
    library("libapp.so")
    abi(copy)
    referencesString("2026-11-phoenix-app-access")
    bytes(copy, staffVerdict)
}

// Reads the stored client every launch decision starts from. Discord's rollout stores Phoenix for accounts
// it moves, so the setting answers both ways.
private val launchClient = method("launchClient") {
    inClass(klass("com.discord.phoenix_launch.PhoenixLaunch"))
    strings("launch_client")
    params(Type.Context)
    returns(Type.String)
}
