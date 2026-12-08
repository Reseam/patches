// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.deezer.core

import app.reseam.deezer.licence.bindings.Licence
import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.whenEnabled

private const val JSON_OBJECT = "org.json.JSONObject"

private class LicenceEdit(val setting: ToggleSetting, val edit: ExtMethod)

private val edits = RunList<LicenceEdit>()

/** Lets [edit] change the licence options while [setting] is on. Requires [licenceOptions]. */
fun PatchRuntime.editLicence(setting: ToggleSetting, edit: ExtMethod) = edits.add(LicenceEdit(setting, edit))

val licenceOptions = patch {
    compatibleWith(DEEZER)

    afterDependents {
        legacyLicence.before {
            edits.values.forEach { whenEnabled(it.setting) { call(it.edit, paramOfType(JSON_OBJECT)) } }
        }
        licenceRights.before {
            val options = call(Licence.parse, param(0))
            whenNotNull(options) {
                edits.values.forEach { whenEnabled(it.setting) { call(it.edit, options) } }
                param(0).assign(options.callVirtual(JSON_OBJECT, "toString", "()Ljava/lang/String;"))
            }
        }
    }
}

private val legacyLicence = method("legacyLicence") {
    strings("too_many_devices", "queuelist_edition")
    hasParam(JSON_OBJECT)
}

private val licenceRights = method("licenceRights") {
    strings("Failed to parse license rights %s")
    params(Type.String)
}
