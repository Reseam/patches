// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtubecommon.reseamMark
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.theme.bindings.ChangeHeader

private object ChangeHeaderResources
private val variants = listOf("lockup", "logo", "wordmark")

private val targetStyles = listOf(
    "Base.Theme.YouTube.Light" to "light",
    "Base.Theme.YouTube.Dark" to "dark",
    "CairoLightThemeRingo2Updates" to "light",
    "CairoDarkThemeRingo2Updates" to "dark",
)

private fun asset(path: String): ByteArray =
    ChangeHeaderResources::class.java.getResourceAsStream("/reseam-header/$path")?.use { it.readBytes() }
        ?: error("reseam-header resource is missing: $path")

val changeHeader = patch(YouTubePatchStrings.changeHeader) {
    description(YouTubePatchStrings.changeHeaderDescription)
    compatibleWith(YOUTUBE)
    dependsOn(reseamMark)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionGeneral, AppearanceSettings.changeHeaderLogo))

    execute {
        variants.forEach { variant ->
            // No typed attr helper exists; this reference-format entry backs the style item.
            resources.addRaw("attr", "reseam_header_$variant", 1u.toUByte(), 0u)
            listOf("light", "dark").forEach { theme ->
                val name = "reseam_header_${variant}_$theme"
                resources.addFile("drawable", name, "res/drawable/$name.xml", asset("drawable/$name.xml"))
            }
        }

        targetStyles.forEach { (style, theme) ->
            resources.style(style) {
                variants.forEach { variant -> this["reseam_header_$variant"] = "@drawable/reseam_header_${variant}_$theme" }
            }
        }

        for (attribute in listOf("ytWordmarkHeader", "ytPremiumWordmarkHeader")) {
            val id = resources.id("attr", attribute)?.toLong() ?: error("attr/$attribute is missing")
            methods("$attribute literals") { literals(id) }.points { literal(id) }.forEach {
                this
                    .captureAs("headerAttribute", Type.Int)
                    .after {
                        capture("headerAttribute").assign(
                            ChangeHeader.headerAttribute(capture("headerAttribute")),
                        )
                    }
            }
        }
    }
}
