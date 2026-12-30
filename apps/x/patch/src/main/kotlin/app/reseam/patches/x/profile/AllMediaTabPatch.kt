// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.userIdType
import app.reseam.patches.x.core.xSettings
import app.reseam.x.profile.bindings.ProfileMedia
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val allMediaTab = patch(XPatchStrings.allMediaTab) {
    description(XPatchStrings.allMediaTabDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.allMediaTab))

    execute {
        gate(ProfileSettings.allMediaTab) {
            profileTabInit.before {
                val view = paramOfType(profileSubTab.descriptor)
                val menu = paramOfType(Type.List)
                whenEqual(view, staticField(videosView)) {
                    menu.assign(ProfileMedia.withView(menu, view))
                    view.assign(staticField(mediaView))
                }
            }
        }
        val all = stringId("profile_tab_title_all").toInt()
        menuTitle.before { whenEqual(thisObject, staticField(mediaView)) { returnValue(int(all)) } }

        // X only makes the Media timeline for a tab without a menu. Not gated, since X restores saved tabs.
        timelineFactory.before {
            val tab = param(0).cast(profileTab.descriptor)
            whenEqual(tab.fieldOfType(profileSubTab.descriptor), staticField(mediaView)) {
                whenTrue(tab.fieldOfType(Type.List).size()) {
                    val noMenu = callStatic("java.util.Collections", "emptyList", "()${Type.List}")
                    val tabWithoutMenu =
                        newInstance(profileTab.descriptor, profileTabInit.proto, staticField(mediaView), tab.fieldOfType(userIdType), noMenu, bool(false))
                    ProfileMedia.keepTimeline(thisObject.call(timelineFactory, tabWithoutMenu, param(1)))
                }
            }
        }
        viewTimeline.before {
            whenEqual(param(0), staticField(mediaView)) {
                val timelines = thisObject.fieldOfType("java.util.LinkedHashMap")
                returnValue(ProfileMedia.timeline(timelines, call(timelineKey, param(0), param(1))).cast(viewTimeline.returnType))
            }
        }
    }
}

private val mediaView = profileSubTab.enumConstant("Media")
private val videosView = profileSubTab.enumConstant("Videos")

private val menuTitle = profileSubTab.method("getMenuTitleResId")

private val profileTabInit = profileTab.method("<init>") {
    param(0, profileSubTab.descriptor)
    custom { parameterTypes.last() == Type.Boolean }
}

private val timelineFactory = method("profileTimelineFactory") {
    calls { owner(viewTimeline.owner); name("<init>") }
}

private val timelineKey = method("viewTimelineKey") {
    params(profileSubTab.descriptor, Type.Boolean)
    returns(klass("viewTimelineKeyClass") { strings("SubTabKey(type=") }.descriptor)
}
