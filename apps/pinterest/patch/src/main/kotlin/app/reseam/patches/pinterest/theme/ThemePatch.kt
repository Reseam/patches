// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.pinterest.theme

import app.reseam.patch.after
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.pinterest.PinterestPatchStrings
import app.reseam.patches.pinterest.core.PINTEREST
import app.reseam.patches.pinterest.core.pinterestSettings
import app.reseam.pinterest.settings.PinterestStrings
import app.reseam.pinterest.settings.ThemeSettings

private const val THEME = "android.content.res.Resources\$Theme"
private const val OVERLAY = "ThemeOverlay.Reseam.Amoled"

// The surfaces Pinterest lifts off the page with a lighter grey.
private val RAISED_SURFACES = listOf(
    "sema_color_background_elevation",
    "sema_color_background_elevated_opaque_default",
    "comp_sheet_color_background_header",
    "comp_sheet_color_background_body",
    "comp_sheet_color_background_footer",
)

// Pinterest tries dark palettes on accounts. The slate ones have a grey page, and their ink twins differ only in black.
private val BLACK_TWINS = mapOf("DENIMSLATEHC_1_3_0" to "DENIMINKHC_1_3_0", "DENIMSLATELC_1_3_0" to "DENIMINKLC_1_3_0")

val theme = patch(PinterestPatchStrings.theme) {
    description(PinterestPatchStrings.themeDescription)
    compatibleWith(PINTEREST)
    settings(pinterestSettings, section(PinterestStrings.sectionTheme, ThemeSettings.amoled))

    execute {
        // Empty by day, so it changes nothing in the light theme.
        val overlay = resources.style(OVERLAY, parent = "@style/ThemeOverlay") {}
        resources.styleIn(OVERLAY, "night") { RAISED_SURFACES.forEach { this[it] = "@android:color/black" } }

        val palettes = klass(palette.returnType)
        gate(ThemeSettings.amoled) {
            palette.after {
                BLACK_TWINS.forEach { (grey, black) ->
                    whenEqual(result, staticField(palettes.enumConstant(grey))) { returnValue(staticField(palettes.enumConstant(black))) }
                }
            }
            fontOverlays.all.ifEmpty { error("No screen applies its font overlay") }.forEach { applied ->
                applied.captureArgumentAs("theme", 0).after {
                    capture("theme").callVirtual(THEME, "applyStyle", "(IZ)V", int(overlay.toInt()), bool(true))
                }
            }
        }
    }
}

private val palette = method("palette") {
    strings("enabled_denim_slate_hc", "enabled_denim_slate_lc")
    accesses { name("DENIMSLATEHC_1_3_0") }
}

// Every themed context gets its palette first and this overlay after it.
private val fontOverlays = methods("fontOverlays") { accesses { name("ThemeOverlay_Pinterest_FontBaseline") } }
    .points("fontOverlay") {
        field { name("ThemeOverlay_Pinterest_FontBaseline") }
        then(within = 3) { invokeVirtual { owner(THEME); name("applyStyle") } }
    }
