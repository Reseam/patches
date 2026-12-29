// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.explore

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.urpTimelines
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.timeline.timelineQueryFilter
import app.reseam.x.explore.bindings.ExploreTabs
import app.reseam.x.settings.ExploreSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.timeline.bindings.TimelineQueryFilter

val customizeExplore = patch(XPatchStrings.customizeExplore) {
    description(XPatchStrings.customizeExploreDescription)
    compatibleWith(X)
    dependsOn(timelineQueryFilter)
    settings(
        xSettings,
        section(
            XSettingsPages.Explore,
            XStrings.sectionExplore,
            ExploreSettings.hideGrokStories,
            ExploreSettings.hideExploreTrends,
            ExploreSettings.hideSportsScores,
            ExploreSettings.hideExplorePosts,
            ExploreSettings.hideTrendingTab,
            ExploreSettings.hideNewsTab,
            ExploreSettings.hideSportsTab,
            ExploreSettings.hideEntertainmentTab,
            ExploreSettings.showEntertainmentTab,
        ),
    )

    execute {
        val entertainment = stringId("widget_news_category_entertainment").toInt()
        appEntry {
            ExploreTabs.init(application, int(entertainment))
            TimelineQueryFilter.hideStories(string(ExploreSettings.hideGrokStories.key), bool(ExploreSettings.hideGrokStories.default))
            TimelineQueryFilter.hideExploreTrends(string(ExploreSettings.hideExploreTrends.key), bool(ExploreSettings.hideExploreTrends.default))
            TimelineQueryFilter.hideSportsScores(string(ExploreSettings.hideSportsScores.key), bool(ExploreSettings.hideSportsScores.default))
            TimelineQueryFilter.hideExplorePosts(string(ExploreSettings.hideExplorePosts.key), bool(ExploreSettings.hideExplorePosts.default))
        }
        ExploreTabs.segmentedTimelineId.implement {
            returnValue(param(0).cast(urpTimeline.descriptor).field(segmentedTimelineId))
        }
        ExploreTabs.newTab.implement {
            val scribe = newInstance(scribeConfig.type, "(${Type.String}${Type.String})V", string("explore"), param(1))
            returnValue(newInstance(urpTimeline.descriptor, newUrpTimeline.proto, param(0), param(2), param(1), scribe, nullObject, nullObject))
        }
        // Every tabbed URP page, Explore included, gets its tab list from the page fragment here.
        urpTimelines.after { returnValue(ExploreTabs.visible(result)) }
    }
}

private val urpTimeline = klass("urpTimeline") { strings("UrpTimeline(title=") }
private val scribeConfig = urpTimeline.labelledField("scribeConfig")
private val newUrpTimeline = urpTimeline.method("<init>") { param(0, Type.String) }

// The field toString prints just before scribeConfig.
private val segmentedTimelineId = urpTimeline.method("toString")
    .point { string(", scribeConfig=") }
    .previous { opcode(Opcode.IGET_OBJECT) }
    .field("segmentedTimelineId")
