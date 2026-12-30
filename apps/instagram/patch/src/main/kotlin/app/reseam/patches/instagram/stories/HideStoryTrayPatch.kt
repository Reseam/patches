// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.stories

import app.reseam.instagram.settings.StorySettings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

private const val FRAME_LAYOUT = "android.widget.FrameLayout"
private const val VIEW_GONE = 8

val hideStoryTray = patch(InstagramPatchStrings.hideStoryTray) {
    description(InstagramPatchStrings.hideStoryTrayDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Stories, StorySettings.hideStoryTray))

    execute {
        gate(StorySettings.hideStoryTray) {
            homeShowsTray.alwaysReturn(false)
            showFloatingTray.alwaysReturn()
            homeSwitcherView.after {
                thisObject.fieldOfType(FRAME_LAYOUT).callVirtual(Type.View, "setVisibility", "(I)V", int(VIEW_GONE))
            }
        }
    }
}

private val trayRow = method("trayRow") { strings("MainFeedStoryTrayBinderGroup.buildRowViewTypes") }

private val trayRendering = trayRow.point { invokeVirtual { name("ordinal") } }
    .previous { invokeVirtual { paramCount(1) } }
    .callee("trayRendering")

private val homeModels = method("homeModels") { strings("MainfeedAdapter.buildModels") }

private val homeShowsTray = method("homeShowsTray") {
    inClass(klass(homeModels.owner))
    calls(trayRendering)
    returns(Type.Boolean)
}

private val showFloatingTray = method("showFloatingTray") { strings("show_tray_fail_reason", "missing_container_view") }

private val homeSwitcherResumed = method("homeSwitcherResumed") { strings("main_feed_feed_switcher_stories_mount_failed") }

// Home with switchable feeds keeps one tray above all of them, in a container of its own.
private val homeSwitcherView get() = klass(homeSwitcherResumed.owner).method("onCreateView")
