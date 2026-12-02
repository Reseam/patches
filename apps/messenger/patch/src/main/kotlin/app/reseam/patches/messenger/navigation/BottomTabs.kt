// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.navigation

import app.reseam.messenger.navigation.bindings.Tabs
import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.messenger.core.MESSENGER

private const val LIST = "java.util.List"

private class TabChange(val name: String, val setting: ToggleSetting, val shown: Boolean, val previous: String?)

private val tabChanges = RunList<TabChange>()

/** Leaves the tab [name] (Messenger's tab enum name, such as PEOPLE) out of the tab bar while [setting] is on. Requires [bottomTabs]. */
fun PatchRuntime.hideTab(name: String, setting: ToggleSetting) = tabChanges.add(TabChange(name, setting, false, null))

/** Adds the tab [name] after [previous] while [setting] is on: in the middle when it is empty, at the end when null. Requires [bottomTabs]. */
fun PatchRuntime.showTab(name: String, previous: String?, setting: ToggleSetting) = tabChanges.add(TabChange(name, setting, true, previous))

val bottomTabs = patch {
    compatibleWith(MESSENGER)

    afterDependents {
        tabConfiguration.captureArgumentAs("tabs", 1).before {
            val tabs = capture("tabs")
            tabChanges.values.forEach { change ->
                whenEnabled(change.setting) {
                    val name = string(change.name)
                    val previous = change.previous?.let(::string) ?: nullObject
                    tabs.assign(if (change.shown) Tabs.withTab(tabs, name, previous) else Tabs.withoutTab(tabs, name))
                }
            }
        }
    }
}

// Built once when the home screen starts.
private val tabConfiguration = method("tabConfiguration") { strings("MessengerTabConfigurationCreator.createTabConfiguration") }
    .point { invokeDirect { name("<init>"); params(LIST, LIST) } }
