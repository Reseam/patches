// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.premium

import app.reseam.discord.bindings.LocalFavorites
import app.reseam.discord.favorites.bindings.LocalFavoritesPackage
import app.reseam.discord.phoenix.features.bindings.Premium
import app.reseam.patch.NativeAbi
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.function
import app.reseam.patch.nativeFunction
import app.reseam.patch.patch
import app.reseam.patch.replaceBytes
import app.reseam.patch.settings.addReactPackage
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.reactPackageList
import app.reseam.patches.discord.phoenix.phoenixRuntime

// No setting reaches the limit in Phoenix's native code, so the patch is chosen instead.
val localFavorites = patch(DiscordPatchStrings.localFavorites) {
    description(DiscordPatchStrings.localFavoritesDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    enabledByDefault(false)

    execute {
        reactPackageList.after { addReactPackage(result, LocalFavoritesPackage.addTo) }
        settingsLogin.before { LocalFavorites.onLogin(param(0)) }
        settingsUpdate.before { LocalFavorites.onSettingsUpdate(param(0)) }
        getFavoritesLimits.after { returnValue(LocalFavorites.favoritesLimits()) }
        useFavoritesLimitUpsell.after { returnValue(LocalFavorites.withoutUpsell(result)) }

        appEntry { Premium.localFavorites() }
        countAgainstLimit.alwaysReturn(0)
        // Where the code compares the account's Nitro tier with full Nitro's.
        limitsArm64.replaceBytes(0x54u, FULL_NITRO_ARM64)
        limitsForAddingArm64.replaceBytes(0x50u, FULL_NITRO_ARM64)
        limitsArm32.replaceBytes(0x36u, FULL_NITRO_ARM32)
        limitsForAddingArm32.replaceBytes(0x42u, FULL_NITRO_ARM32)
    }
}

private val FULL_NITRO_ARM64 = byteArrayOf(0x68, 0x00, 0x80.toByte(), 0x52) // mov w8, #3
private val FULL_NITRO_ARM32 = byteArrayOf(0x03, 0x20) // movs r0, #3

private val settingsLogin = function {
    name("handleConnectionOpen")
    strings("userSettingsProto", "runMigrations", "triggeredMigrations")
    paramCount(1)
}

private val settingsUpdate = function {
    name("handleUserSettingsProtoUpdate")
    strings("resetEditInfo", "mergeTopLevelFields", "editInfo")
    paramCount(1)
}

private val getFavoritesLimits = function {
    name("getFavoritesLimits")
    strings("FREE_FAVORITE_LIMIT", "isPremiumExactly", "TIER_2")
    paramCount(0)
}

private val useFavoritesLimitUpsell = function {
    name("useFavoritesLimitUpsell")
    strings("FREE_FAVORITE_LIMIT", "useStateFromStores")
    paramCount(0)
}

/** Counts the favorites that aren't categories. */
private val countAgainstLimit = nativeFunction("favoritesCountAgainstLimit") {
    library("libapp.so")
    bytes(NativeAbi.ARM64_V8A, "28 b9 8d 52 08 68 68 38 1f 09 00 71 e1 00 00 54 f3 03 1f aa")
    bytes(NativeAbi.ARMEABI_V7A, "90 f8 dd 1f 00 24 02 29")
}

private val limitsArm64 = limits(NativeAbi.ARM64_V8A, "08 1c 00 12 09 19 80 52 6a 00 80 52 1f 0d 00 71 e0 23 00 91")

private val limitsArm32 = limits(NativeAbi.ARMEABI_V7A, "c0 b2 c2 1e 18 bf 01 22 03 28 4f f0 c8 00")

private val limitsForAddingArm64 = limits(NativeAbi.ARM64_V8A, "08 1c 00 12 09 19 80 52 6a 00 80 52 1f 0d 00 71 e0 03 14 aa")

private val limitsForAddingArm32 = limits(NativeAbi.ARMEABI_V7A, "c8 21 c0 b2 c2 1e")

private fun limits(copy: NativeAbi, pattern: String) = nativeFunction("favoritesLimits") {
    library("libapp.so")
    abi(copy)
    bytes(copy, pattern)
}
