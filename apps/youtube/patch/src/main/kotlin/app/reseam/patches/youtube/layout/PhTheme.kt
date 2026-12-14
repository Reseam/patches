// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.MAIN_ACTIVITY
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.internal.seekbarColor
import app.reseam.patches.youtubecommon.lithoColorHook
import app.reseam.patches.youtubecommon.registerLithoColorHook
import app.reseam.youtube.theme.bindings.PhTheme

private object PhThemeResources

private const val APP_NAME = "PornHub"
private const val ACCENT = "#FFFF9900"
private const val ACCENT_OPACITY_90 = "#E6FF9900"

private val launcherIcons = listOf("ringo2_ic_launcher", "ringo2_ic_launcher_round")
private const val NOTIFICATION_ICON = "ic_stat_yt_notification_logo"
// The favicon's background, behind its letters on the adaptive launcher icon.
private const val ICON_BACKGROUND = "#FFFF9000"

// Vector drawables converted from the favicon and logo SVGs by Android Studio's Svg2Vector. The
// header insets the logo 14dp from the leading edge in a 48dp bar, like the app's own wordmark.
// The theme extension shows reseam_theme_logo over the startup animation and in place of the
// YouTube icon the servers send for the empty home feed.
private val drawables = listOf(
    "ph_theme_icon_letters",
    "ph_theme_icon_monochrome",
    "ph_theme_logo",
    "ph_theme_header",
    "reseam_theme_logo",
    "ph_theme_splash_animation",
)
// The startup animation the app plays when its Lottie experiment is off.
private val startupAnimations = listOf("startup_animation_dark", "startup_animation_light")

// The brand reds and the colors that alias them; newer releases add the palette constants.
private val accentColors = listOf(
    "yt_youtube_red",
    "yt_youtube_red_cairo",
    "yt_medium_red",
    "yt_medium_red_cairo",
    "yt_ref_color_constants_expressive_red_red50",
    "yt_ref_color_constants_baseline_red_medium_red",
)
private val accentColorsOpacity90 = listOf("yt_medium_red_opacity90", "yt_medium_red_opacity90_cairo")

private val headerStyles = listOf(
    "Base.Theme.YouTube.Light",
    "Base.Theme.YouTube.Dark",
    "CairoLightThemeRingo2Updates",
    "CairoDarkThemeRingo2Updates",
)

private fun asset(name: String): ByteArray =
    PhThemeResources::class.java.getResourceAsStream("/ph-theme/$name")?.use { it.readBytes() }
        ?: error("ph-theme resource is missing: $name")

private fun resourcePath(type: String, qualifiers: String, file: String) =
    "res/$type${if (qualifiers.isEmpty()) "" else "-$qualifiers"}/$file"

val phTheme = patch(YouTubePatchStrings.phTheme) {
    description(YouTubePatchStrings.phThemeDescription)
    compatibleWith(YOUTUBE)
    enabledByDefault(false)
    // Custom branding labels the app and its launcher aliases; running after it lets this name and icon win.
    // The seekbar color hooks paint the player and feed gradients in the theme accent, and route the
    // Lottie startup animation through the theme extension.
    dependsOn(customBranding, lithoColorHook, seekbarColor)

    execute {
        fun addDrawable(name: String, data: ByteArray) = resources.addFile("drawable", name, "res/drawable/$name.xml", data)

        resources.addString("ph_theme_name", APP_NAME)
        val launchers = manifest.edit {
            findByTag("application").single()["android:label"] = "@string/ph_theme_name"
            findByTag("activity-alias")
                .filter { it["android:targetActivity"] == MAIN_ACTIVITY && it["android:label"] != null }
                .onEach {
                    it["android:label"] = "@string/ph_theme_name"
                    it["android:icon"] = "@mipmap/ringo2_ic_launcher"
                }
                .size
        }
        log.info("Name: the application and $launchers launcher aliases are labeled $APP_NAME.")

        resources.addColor("ph_theme_icon_background", ICON_BACKGROUND)
        // Each file compiles as it is added, so what a drawable references must come first.
        resources.addFile("animator", "ph_theme_splash_hold", "res/animator/ph_theme_splash_hold.xml", asset("ph_theme_splash_hold.xml"))
        drawables.forEach { addDrawable(it, asset("$it.xml")) }

        val launcherIcon = asset("ph_theme_launcher.xml")
        launcherIcons.forEach { icon ->
            val files = resources.files("mipmap", icon).ifEmpty { error("mipmap/$icon is missing") }
            files.forEach { file ->
                resources.addFile("mipmap", icon, resourcePath("mipmap", file.qualifiers, "ph_theme_$icon.xml"), launcherIcon, file.qualifiers)
            }
            log.info("Icon: mipmap/$icon (${files.joinToString { it.qualifiers }}) shows the favicon.")
        }

        headerStyles.forEach { style ->
            if (!resources.exists("style", style)) error("style/$style is missing")
            resources.style(style) {
                this["ytWordmarkHeader"] = "@drawable/ph_theme_header"
                this["ytPremiumWordmarkHeader"] = "@drawable/ph_theme_header"
            }
            log.info("Header: style/$style shows the logo.")
        }

        val splashAnimation = asset("ph_theme_splash_animation.xml")
        startupAnimations.forEach { animation ->
            val files = resources.files("drawable", animation).ifEmpty { error("drawable/$animation is missing") }
            files.forEach { file ->
                resources.addFile("drawable", animation, resourcePath("drawable", file.qualifiers, "ph_theme_$animation.xml"), splashAnimation, file.qualifiers)
            }
            log.info("Splash: drawable/$animation (${files.joinToString { it.qualifiers }}) shows the logo.")
        }
        // The Lottie startup animation, which seekbarColor routes through the theme extension, keeps
        // playing since its end dismisses the splash; the extension hides its frames behind the logo.

        elementsImageDrawable.after {
            val view = thisObject.call(elementsImageTargetView)
            whenTrue(param(1).call(elementsImageSourceCount)) {
                val url = param(1).call(elementsImageSource, int(0)).call(elementsImageSourceUrl)
                result.assign(PhTheme.getBrandImage(result, url, view))
            } otherwise {
                result.assign(PhTheme.getBrandImage(result, nullObject, view))
            }
        }
        log.info("Home: ${elementsImageDrawable.descriptor} shows the logo in place of the YouTube icon the servers send.")

        val notificationIcons = resources.files("drawable", NOTIFICATION_ICON).ifEmpty { error("drawable/$NOTIFICATION_ICON is missing") }
        val notificationIcon = asset("ph_theme_notification.xml")
        notificationIcons.forEach { file ->
            resources.addFile("drawable", NOTIFICATION_ICON, resourcePath("drawable", file.qualifiers, "ph_theme_notification.xml"), notificationIcon, file.qualifiers)
        }
        log.info("Notification: drawable/$NOTIFICATION_ICON (${notificationIcons.joinToString { it.qualifiers }}) shows the favicon's letters.")

        resources.addColor("reseam_theme_accent", ACCENT)
        listOf("yt_youtube_red", "yt_medium_red").forEach {
            if (!resources.exists("color", it)) error("color/$it is missing")
        }
        val replaced = accentColors.filter { resources.exists("color", it) }
            .onEach { resources.addColor(it, "@color/reseam_theme_accent") } +
            accentColorsOpacity90.filter { resources.exists("color", it) }
                .onEach { resources.addColor(it, ACCENT_OPACITY_90) }

        registerLithoColorHook(PhTheme.getAccentColor)
        log.info("Accent: ${replaced.joinToString()} and Litho brand reds are $ACCENT.")
    }
}
