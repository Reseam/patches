// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.appearance

import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD

// Google Play delivers these only to the original app. Both clients look for them in the app first.
val displayNameFonts = patch(DiscordPatchStrings.displayNameFonts) {
    description(DiscordPatchStrings.displayNameFontsDescription)
    compatibleWith(DISCORD)

    execute {
        DisplayNameFonts.names.forEach { files.write("assets/fonts/$it.ttf", DisplayNameFonts.read(it)) }
        val defaultFont = files.read("assets/fonts/ggsans-Normal.ttf") ?: error("assets/fonts/ggsans-Normal.ttf is missing")
        DisplayNameFonts.withheld.forEach { files.write("assets/fonts/$it.ttf", defaultFont) }
        appEntry { setStatic(fontsAvailable, bool(true)) }
    }
}

private object DisplayNameFonts {
    val names = listOf(
        "8Bit-Normal",
        "Headbang-Normal",
        "Jellybean-Normal",
        "Journal-Bold",
        "Mainframe-Bold",
        "Modern-Medium",
        "MonkeyBars-Bold",
        "Sakura-Normal",
        "Tempo-SemiBold",
        "Vampyre-Normal",
    )

    // Their licenses don't allow shipping them, and before Android 10 a missing font crashes Discord.
    val withheld = listOf("Medieval-Normal", "Pricedown-Bold")

    fun read(name: String) = javaClass.getResource("/fonts/$name.ttf")!!.readBytes()
}

/** Set once Play has delivered the fonts. React Native doesn't look for them before. */
private val fontsAvailable =
    klass("com.discord.on_demand_resource.OnDemandResourceModule").method("hasOnDemandResource") {
        returns(Type.Boolean)
    }.field("fontsAvailable") { type(Type.Boolean) }
