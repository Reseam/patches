// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.features

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.flags.bindings.FlagOverrides
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings

private class FlagGroup(val disable: List<String> = emptyList(), val enable: List<String> = emptyList())

private val FLAG_GROUPS: Map<ToggleSetting, FlagGroup> = mapOf(
    // Answers stays on while any one of the three rollout flags is on.
    RedditSettings.hideAnswers to FlagGroup(disable = listOf(
        "answers_rollout",
        "answers_geo_allow_list",
        "answers_locale_allow_list",
        "android_ai_search_tab",
        "android_ai_search_tab_optimistic_loading_ks",
        "android_pdp_answers",
        "android_answers_text_selection_entry_point",
        "android_answers_pdp_preview",
    )),
    RedditSettings.hideNarratedPosts to FlagGroup(disable = listOf(
        "android_reddit_play",
        "android_reddit_play_seo_ks",
    )),
    RedditSettings.hideNotificationPrompts to FlagGroup(disable = listOf(
        "android_post_pn_reenablement_prompt",
        "android_comment_pn_reenablement_prompt",
        "android_return_pn_prompt_triggers",
        "android_return_pn_prompt_post_trigger",
    )),
    RedditSettings.hideUpdateNudges to FlagGroup(disable = listOf(
        "android_nudge_immediate_app_update",
        "android_hint_nudge_app_update",
    )),
    RedditSettings.hideShareNudges to FlagGroup(disable = listOf(
        "android_post_create_share_nudge",
        "android_post_save_share_nudge",
        "android_post_create_repost_toast",
    )),
    RedditSettings.hideComposerPrompts to FlagGroup(disable = listOf(
        "android_inspiration_prompt_community",
        "android_inspiration_prompt_no_community",
    )),
    RedditSettings.hidePremiumUpsells to FlagGroup(disable = listOf(
        "android_econ_premium_ads_overflow_menu",
        "android_pro_native_upsell",
    )),
    RedditSettings.disableAdAutoplay to FlagGroup(disable = listOf(
        "android_ads_pdp_3_video_v2",
        "android_ads_animated_convo_video_previews",
    )),
    RedditSettings.hideSearchAds to FlagGroup(disable = listOf("android_search_ads_ff")),
    // Inputs of the Home and Popular feed queries; the Hide feed units patch hides what still arrives.
    RedditSettings.skipFeedUnitRequests to FlagGroup(disable = listOf(
        "android_trending_feed_unit_ks",
        "android_storycluster_popular",
        "android_feed_video_carousel",
        "android_continuous_onboarding_in_feed",
    )),
    RedditSettings.disableVideoChaining to FlagGroup(disable = listOf("android_fbp_m1_vertical_chaining")),
    // The server-driven bottom bar reads dynamic_games_tab_android instead of the Games nav flag.
    RedditSettings.hideGames to FlagGroup(disable = listOf(
        "android_games_bottom_nav",
        "dynamic_games_tab_android",
        "android_games_feed",
        "android_community_drawer_game_ks",
        "android_devvit_games_feed_prewarm",
    )),
    RedditSettings.hideAchievementToasts to FlagGroup(enable = listOf("android_achievements_hide_progress_toast")),
    RedditSettings.hideChatDiscovery to FlagGroup(enable = listOf("android_chat_discovery_hidden_ks")),
)

val disableFeatures = patch(RedditPatchStrings.disableFeatures) {
    description(RedditPatchStrings.disableFeaturesDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionFeatures, *FLAG_GROUPS.keys.toTypedArray()))

    execute {
        FlagOverrides.spec.implement {
            returnValue(string(FLAG_GROUPS.entries.joinToString(";") { (setting, group) ->
                "${setting.key}|${setting.default}|${group.disable.joinToString(",")}|${group.enable.joinToString(",")}"
            }))
        }
        hideSearchAnswers()
        val flagReader = klass(experimentReader.owner).classDef.interfaces.single { type ->
            bytecode.findClass(type)?.virtualMethods.orEmpty().any { it.name == experimentReader.name && it.proto == experimentReader.proto }
        }
        for (reader in bytecode.classesImplementing(flagReader).map { klass(it.descriptor) }) {
            // Whether a flag is on. A flag ending in _ks is a kill switch, on until Reddit kills its feature.
            reader.methods { param(0, Type.String); returns(Type.Boolean) }.forEach {
                before {
                    whenTrue(FlagOverrides.isDisabled(param(0))) { returnFalse() }
                    whenTrue(FlagOverrides.isForced(param(0))) { returnTrue() }
                }
            }
            // The variant a flag has. Reddit treats no variant as off.
            reader.methods { param(0, Type.String); returns(Type.String) }.forEach {
                before { whenTrue(FlagOverrides.isDisabled(param(0))) { returnNull() } }
            }
        }
    }
}

// One of Reddit's flag readers, which all share an interface.
private val experimentReader = method("experimentReader") {
    calls(klass("com.reddit.common.experiments.ExperimentVariant").method("getName"))
    params(Type.String, Type.Boolean, Type.Boolean, Type.Boolean)
    returns(Type.Boolean)
}
