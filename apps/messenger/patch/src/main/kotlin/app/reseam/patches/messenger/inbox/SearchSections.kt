// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.emptyList

private class HiddenSection(val type: String, val setting: ToggleSetting)

private val hiddenSections = RunList<HiddenSection>()

/** Builds the search section [type], such as NULL_STATE_AI_BOTS, without rows while [setting] is on. Requires [searchSections]. */
fun PatchRuntime.hideSearchSection(type: String, setting: ToggleSetting) = hiddenSections.add(HiddenSection(type, setting))

val searchSections = patch {
    compatibleWith(MESSENGER)

    afterDependents {
        sectionCreated.before {
            val type = param(0).callVirtual("java.lang.Enum", "name", proto(Type.String))
            hiddenSections.values.forEach { section ->
                whenTrue(string(section.type).callVirtual(Type.String, "equals", proto(Type.Boolean, Type.Object), type)) {
                    whenEnabled(section.setting) { param(1).assign(emptyList()) }
                }
            }
        }
    }
}

// Built by a static factory, so the constants have no enum fields to match by name.
private val sectionType = klass("searchSectionType") { strings("NULL_STATE_AI_BOTS", "NULL_STATE_RECENTLY_VIEWED_REELS") }

private val sectionCreated = method("searchSection") {
    name("<init>")
    param(0, sectionType.descriptor)
    param(1, IMMUTABLE_LIST)
}
