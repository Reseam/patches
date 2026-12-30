// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.MethodTarget
import app.reseam.patch.OptionPath
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ReseamPatch
import app.reseam.patch.XmlElement
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.resourceRef
import app.reseam.patch.settings.ChoiceSetting
import app.reseam.patch.settings.SettingsHost
import app.reseam.patch.settings.SettingsPage
import app.reseam.patch.settings.StringRef
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.section
import app.reseam.patches.bundle.LauncherAlias
import app.reseam.patches.bundle.addLauncherAliases
import app.reseam.youtube.branding.bindings.CustomBranding
import app.reseam.youtubecommon.settings.YouTubeCommonStrings

/** The launcher entry the branded aliases replace. */
class Launcher(
    /** The activity every alias opens. */
    val activity: String,
    /** The manifest entry that carries the launcher filter. */
    val entry: String,
    /** Which of the entry's intent filters each alias carries too. */
    val movesFilter: (XmlElement) -> Boolean = { true },
)

/**
 * Launcher icon and name presets, offered by [nameSetting] and [iconSetting] in [section] of
 * [page]; their choices name the aliases. Every alias exists in every build: Android keeps an alias's enabled state across
 * updates, so dropping the one a user selected would leave the app without a launcher entry.
 */
fun customBrandingFor(
    app: CompatiblePackage,
    host: SettingsHost,
    page: SettingsPage,
    section: StringRef,
    nameSetting: ChoiceSetting,
    iconSetting: ChoiceSetting,
    launcher: Launcher,
    activityOnCreate: MethodTarget,
    extra: PatchRuntime.() -> Unit = {},
): ReseamPatch = patch(YouTubeCommonPatchStrings.customBranding) {
    description(YouTubeCommonPatchStrings.customBrandingDescription)
    compatibleWith(app)
    dependsOn(host, reseamMark)
    val customName = stringOption(
        "customName",
        title = YouTubeCommonPatchStrings.customBrandingCustomName,
        description = YouTubeCommonPatchStrings.customBrandingCustomNameDescription,
    )
    val customIcon = pathOption(
        "customIcon",
        title = YouTubeCommonPatchStrings.customBrandingCustomIcon,
        description = YouTubeCommonPatchStrings.customBrandingCustomIconDescription,
    )
    fun names(name: String?) = nameSetting.withCustom(name?.let(::Verbatim))
    fun icons(icon: OptionPath?) = iconSetting.withCustom(icon?.let { YouTubeCommonStrings.customBrandingIconCustom })
    fun iconResource(style: String, original: String) = when (style) {
        CUSTOM -> "@mipmap/reseam_launcher_custom"
        else -> brandIcons[style]?.let { "@mipmap/$it" } ?: original
    }
    settings(host) {
        listOf(section(page, section, names(options.getOrNull(customName)), icons(options.getOrNull(customIcon))))
    }

    execute {
        val icon = options.getOrNull(customIcon)
        val names = names(options.getOrNull(customName))
        val icons = icons(icon)
        // A launcher name is the app's own name, so its choices are shown as written.
        names.choices.forEach { resources.addString("reseam_branding_name_${it.value}", (it.title as Verbatim).text) }

        val originalIcon = manifest.edit { findByTag("application").single()["android:icon"] }
            ?.let(::resourceRef)?.let(resources::reference)
            ?: error("the application has no launcher icon")
        addBrandingIcons(iconSetting.choices.mapNotNull { brandIcons[it.value] }, icon)

        manifest.setAttributeString("application", "label", "@string/reseam_branding_name_${names.default}")
        val nameValues = nameSetting.choices.map { it.value } + CUSTOM
        val iconValues = iconSetting.choices.map { it.value } + CUSTOM
        val aliases = iconValues.flatMap { style -> nameValues.map { name -> style to name } }
        addLauncherAliases(
            launcher.activity,
            launcher.entry,
            aliases.map { (style, name) ->
                LauncherAlias(
                    ".reseam_${style}_$name",
                    label = "@string/reseam_branding_name_${names.offered(name)}",
                    icon = iconResource(icons.offered(style), originalIcon),
                    enabled = style == icons.default && name == names.default,
                )
            },
            launcher.movesFilter,
        )

        activityOnCreate.before { CustomBranding.setBranding(string(nameSetting.key), string(iconSetting.key)) }
        extra()
    }
}
