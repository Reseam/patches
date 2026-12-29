// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.customization

import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.theme.bindings.MaterialYou
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.onShown
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.resourceId
import app.reseam.patches.instagram.core.signatureCheck

private const val THEME = "android.content.res.Resources\$Theme"
private const val THEMED_CONTEXT = "android.view.ContextThemeWrapper"
private const val OVERLAY = "ReseamMaterialYou"
private const val LIGHT_COLORS = "IgdsPrismSemanticColorsExperimentLight"

private val INSTAGRAM_STYLES = listOf("IgdsPrismSemanticColorsExperiment", "IgdsSemanticColors")

val materialYou = patch(InstagramPatchStrings.materialYou) {
    description(InstagramPatchStrings.materialYouDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionAppearance, AppearanceSettings.materialYou))

    execute {
        addColors(OVERLAY, parent = "@null", ThemeColor::light, ThemeColor::dark)
        INSTAGRAM_STYLES.forEach {
            addColors("Reseam$it", "@style/$it", ThemeColor::light, ThemeColor::dark)
            addColors("Reseam${it}Light", "@style/${it}Light", ThemeColor::light, ThemeColor::light)
            addColors("Reseam${it}Dark", "@style/${it}Dark", ThemeColor::dark, ThemeColor::dark)
        }
        val lightColors = resourceId("style", LIGHT_COLORS)
        val lightTheme = method("lightTheme") { literals(lightColors) }
        val themes = klass(lightTheme.owner)
        val activityOverlays = method("activityOverlays") {
            inClass(themes)
            params(Type.Context)
            returns(Type.Void)
            calls { owner(THEME); name("applyStyle") }
        }
        val colorStyle = method("colorStyle") {
            inClass(themes)
            params()
            returns(Type.Int)
        }
        val themedContexts = methods("themedContexts") {
            inClass(themes)
            calls { owner(THEMED_CONTEXT); name("<init>") }
        }.points("themedContexts") { invokeDirect { owner(THEMED_CONTEXT); name("<init>") } }.all
        check(themedContexts.isNotEmpty()) { "Nothing puts a color style on a context" }

        appEntry { MaterialYou.init(application) }
        onShown(AppearanceSettings.materialYou) { returnValue(MaterialYou.hasSystemColors()) }
        gate(AppearanceSettings.materialYou) {
            activityOverlays.after { MaterialYou.overlay(param(0), string(OVERLAY)) }
            colorStyle.after { returnValue(MaterialYou.style(result)) }
            themedContexts.forEach {
                it.captureArgumentAs("style", 2, Type.Int).before { capture("style").assign(MaterialYou.style(capture("style"))) }
            }
            COMPOSE_SHADES.forEach { (palette, shades) ->
                klass(palette).method("<clinit>").after {
                    for ((systemColor, names) in shades) {
                        for (name in names) {
                            val shade = klass(palette).field(name)
                            setStatic(shade, MaterialYou.composeColor(string("system_$systemColor"), staticField(shade)))
                        }
                    }
                }
            }
        }
    }
}

private fun PatchRuntime.addColors(style: String, parent: String, day: (ThemeColor) -> String?, night: (ThemeColor) -> String?) {
    resources.style(style, parent) {}
    for ((qualifiers, shade) in listOf("v31" to day, "night-v31" to night)) {
        resources.styleIn(style, qualifiers) {
            for (color in THEME_COLORS) {
                val systemColor = shade(color) ?: continue
                color.attributes.forEach { this["igds_color_$it"] = "@android:color/system_$systemColor" }
            }
        }
    }
}
