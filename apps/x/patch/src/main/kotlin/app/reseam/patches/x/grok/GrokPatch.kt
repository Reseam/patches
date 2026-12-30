// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.grok

import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.settings.valueOf
import app.reseam.patch.skipWhen
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.drawerItems
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.disableFeatureSwitches
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches
import app.reseam.patches.x.profile.profileMenuItems
import app.reseam.patches.x.profile.profileMenuItemsInit
import app.reseam.x.navigation.bindings.Drawer
import app.reseam.x.settings.GrokSettings
import app.reseam.x.settings.XStrings

val grok = patch(XPatchStrings.grok) {
    description(XPatchStrings.grokDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(
        xSettings,
        section(
            XSettingsPages.Grok,
            XStrings.sectionGrok,
            GrokSettings.hideGrokTab,
            GrokSettings.hideGrokPostButton,
            GrokSettings.keepViewCounts,
            GrokSettings.hideGrokPrompts,
            GrokSettings.hideGrokImageTools,
            GrokSettings.hideGrokComposer,
            GrokSettings.hideGrokTextSelection,
            GrokSettings.hideGrokDrawerEntry,
        ),
    )

    execute {
        // The tab list keeps GROK only while this switch is on.
        disableFeatureSwitches(GrokSettings.hideGrokTab, "android_webview_grok_tab_enabled")

        // The header button is built only while this switch is on, before any per-post flag.
        // Some accounts get a Grok button where the view count goes.
        disableFeatureSwitches(
            GrokSettings.hideGrokPostButton,
            "grok_android_analyze_timelines_enabled",
            "grok_android_analyze_ads_enabled",
            "android_grok_replaces_view_count_enabled",
        )
        // X moved Grok from a post's header to the place of its views. Hiding Grok wins, since its values are set first.
        forceFeatureSwitches(
            GrokSettings.keepViewCounts,
            "android_grok_replaces_view_count_enabled" to "false",
            "grok_android_analyze_timelines_enabled" to "true",
        )
        // The profile header leaves out any menu item that is null. The constructor taking a defaults mask delegates here.
        gate(GrokSettings.hideGrokPostButton) {
            profileMenuItemsInit.after {
                thisObject.set(askGrokItem, nullObject)
            }
        }

        gate(GrokSettings.hideGrokDrawerEntry) {
            drawerItems.after { returnValue(Drawer.withoutGrok(result)) }
        }

        disableFeatureSwitches(
            GrokSettings.hideGrokPrompts,
            "grok_android_download_grok_cta_enabled",
            "grok_android_imagine_cta_enabled",
            "grok_android_imagine_cta_profile_enabled",
            "grok_android_imagine_create_your_own_enabled",
        )
        disableFeatureSwitches(GrokSettings.hideGrokImageTools, "grok_android_imagine_make_video", "grok_android_imagine_edit_image")
        disableFeatureSwitches(GrokSettings.hideGrokComposer, "grok_mobile_post_composer_is_enabled")

        // Selecting text in a post builds the menu in order; Ask Grok is the item added with its title.
        val askGrokSelection = stringId("text_selection_action_ask_grok")
        method("postTextSelectionMenu") { name("onCreateActionMode"); literals(askGrokSelection) }
            .point { literal(askGrokSelection) }
            .next { invokeInterface { name("add") } }
            .skipWhen { valueOf(GrokSettings.hideGrokTextSelection) }
    }
}

private val askGrokItem = profileMenuItems.labelledField("askGrokItem")
