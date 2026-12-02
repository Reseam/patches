// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.graphql

import app.reseam.facebook.graphql.bindings.QueryVariables
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patches.facebook.core.FACEBOOK

// Every GraphQL request's variables are set through this kept class.
val queryVariables = patch {
    compatibleWith(FACEBOOK)

    execute {
        booleanVariable.before { param(1).assign(QueryVariables.bool(param(0), param(1))) }
    }
}

/** Sends each of [variables] with the value it maps to while [setting] is on. Requires [queryVariables]. */
fun PatchRuntime.forceQueryVariables(setting: ToggleSetting, variables: Map<String, Boolean>) = appEntry {
    val key = string(setting.key)
    val default = bool(setting.default)
    variables.forEach { (variable, value) -> QueryVariables.force(string(variable), bool(value), key, default) }
}

/** Sends each of [variables] as false while [setting] is on, which leaves the part it asks for out of the response. Requires [queryVariables]. */
fun PatchRuntime.disableQueryVariables(setting: ToggleSetting, vararg variables: String) =
    forceQueryVariables(setting, variables.associateWith { false })

private val booleanVariable = method("booleanVariable") {
    inClass(klass("com.facebook.graphql.query.GraphQlQueryParamSet"))
    params(Type.String, "java.lang.Boolean")
    returns(Type.Void)
}
