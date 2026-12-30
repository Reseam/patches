// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.FUNCTION0
import app.reseam.patches.x.core.FUNCTION1
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.drawableId
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.newIcon
import app.reseam.patches.x.core.singleton
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.xIcon
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.timeline.timeline
import app.reseam.patches.x.timeline.timelineEvents
import app.reseam.patches.x.timeline.timelineInit
import app.reseam.patches.x.timeline.timelineKind
import app.reseam.patches.x.timeline.timelineRefreshEvent
import app.reseam.x.compose.bindings.MediaFilterClick
import app.reseam.x.profile.bindings.ProfileMenu
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val mediaFilterButtons = patch(XPatchStrings.mediaFilterButtons) {
    description(XPatchStrings.mediaFilterButtonsDescription)
    compatibleWith(X)
    dependsOn(hideMediaItems)
    settings(xSettings, section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.mediaFilterButtons))

    execute {
        ProfileMenu.newItem.implement {
            val values = menuItemInit.parameterTypes.map { type ->
                when (type) {
                    Type.String -> param(0)
                    xIcon.descriptor -> newIcon(param(1))
                    menuItemEvent.type -> param(2).cast(menuItem.descriptor).field(menuItemEvent)
                    Type.Int -> int(0)
                    else -> nullObject
                }
            }
            returnValue(newInstance(menuItem.descriptor, menuItemInit.proto, *values.toTypedArray()))
        }
        ProfileMenu.newRow.implement {
            val values = menuRowInit.parameterTypes.map { type ->
                when (type) {
                    Type.String -> param(0)
                    xIcon.descriptor -> newIcon(param(1))
                    FUNCTION0 -> newInstance(MediaFilterClick.descriptor, "(${Type.Object})V", param(2))
                    Type.Int -> int(0)
                    else -> param(3).cast(menuRow.descriptor).fieldOfType(type)
                }
            }
            returnValue(newInstance(menuRow.descriptor, menuRowInit.proto, *values.toTypedArray()))
        }
        ProfileMenu.buttonOf.implement {
            whenInstanceOf(param(0), menuRow.descriptor) {
                val click = param(0).cast(menuRow.descriptor).fieldOfType(FUNCTION0)
                whenInstanceOf(click, MediaFilterClick.descriptor) {
                    returnValue(click.cast(MediaFilterClick.descriptor).fieldOfType(Type.Object))
                }
            }
            returnNull()
        }
        ProfileMenu.refresh.implement {
            param(0).cast(timeline.descriptor).call(timelineEvents, staticField(refreshTimeline))
            returnVoid()
        }
        MediaFilterClick.invoke.implement {
            ProfileMenu.toggle(thisObject.fieldOfType(Type.Object))
            returnValue(staticField(unitInstance))
        }

        val replies = drawableId("ic_vector_reply_stroke")
        val hiddenReplies = drawableId("ic_vector_reply_off")
        val gifs = drawableId("ic_vector_gif_compose")
        val hiddenGifs = drawableId("ic_vector_gif_compose_off")
        appEntry { ProfileMenu.initMenu(int(replies), int(hiddenReplies), int(gifs), int(hiddenGifs)) }

        timelineInit.after {
            val source = thisObject.fieldOfType(timelineKind.owner)
            ProfileMenu.trackMedia(thisObject, source.callInterface(timelineKind.owner, timelineKind.name, timelineKind.proto))
        }
        gate(ProfileSettings.mediaFilterButtons) {
            for (init in listOf(bannerMenuInit, profileMenuItemsInit)) {
                init.before {
                    val items = paramOfType(toImmutableList.returnType)
                    items.assign(call(toImmutableList, ProfileMenu.withButtons(items)))
                }
            }
        }
        menuItemRow.after { returnValue(ProfileMenu.rowOf(param(0), result).cast(menuRow.descriptor)) }
        drawMenuRows.before {
            val rows = paramOfType(toImmutableList.returnType)
            rows.assign(call(toImmutableList, ProfileMenu.upToDate(rows)))
        }
    }
}

private val menuItem = klass("profileMenuItem") { strings("ProfileMenuItem(text=") }
private val menuItemInit = menuItem.method("<init>")
private val menuItemEvent = menuItem.labelledField("clickEvent")
private val menuItemRow = method("profileMenuItemRow") { params(menuItem.descriptor, FUNCTION1) }

private val menuRow = classTarget("menuRow") { bytecode.findClass(menuItemRow.returnType)!! }
private val menuRowInit = menuRow.method("<init>")

// Draws the rows of any menu in an app bar.
private val drawMenuRows = method("drawMenuRows") {
    hasParam(toImmutableList.returnType)
    accesses { owner(menuRow.descriptor) }
}

private val bannerMenuInit = klass("profileBannerMenu") { strings("ProfileCoverTrailingActions(grok=") }.method("<init>")

private val overflowItems = profileMenuItems.labelledField("overflowItems")

private val toImmutableList = method("toImmutableList") {
    params("java.lang.Iterable")
    returns(overflowItems.type)
}

private val refreshTimeline = timelineRefreshEvent.singleton("refreshTimeline")
