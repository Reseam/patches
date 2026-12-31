// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.hide

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.fieldOfType
import app.reseam.patch.method
import app.reseam.patch.settings.gate
import app.reseam.youtube.hidelayout.bindings.RelatedVideos
import app.reseam.youtube.settings.PlayerSettings

private const val BYTES = "[B"

internal fun PatchRuntime.hideRelatedVideos() {
    RelatedVideos.elementOf.implement {
        whenInstanceOf(param(0), elementRow.owner) { returnValue(param(0).cast(elementRow.owner).fieldOfType(BYTES)) }
        returnNull()
    }
    gate(PlayerSettings.hideRelatedVideos) {
        sectionRows.after { result.assign(RelatedVideos.withoutRelated(result)) }
    }
}

private val sectionRows = method("sectionRows") {
    params(Type.List)
    returns(Type.List)
    callsMethod { name == "<init>" && parameterTypes.take(3) == listOf(Type.Int, Type.List, Type.List) }
}

private val elementRow = method("elementRow") {
    name("<init>")
    paramCount(1)
    calls { returns(BYTES) }
    custom {
        classDef.instanceFields.map { it.fieldType }.containsAll(parameterTypes + BYTES) &&
            classDef.methods.any { it.name == "equals" }
    }
}
