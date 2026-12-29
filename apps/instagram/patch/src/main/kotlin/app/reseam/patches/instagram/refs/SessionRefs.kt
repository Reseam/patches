// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.refs

import app.reseam.instagram.refs.bindings.Session
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.INSTAGRAM_ACTIVITY
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.core.userId

val sessionRefs = patch {
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)

    execute {
        Session.sessionOf.implement {
            whenInstanceOf(param(0), INSTAGRAM_ACTIVITY) {
                val session = param(0).cast(INSTAGRAM_ACTIVITY).call(activitySession)
                whenInstanceOf(session, USER_SESSION) { returnValue(session) }
            }
            returnNull()
        }
        Session.accountId.implement { returnValue(param(0).cast(USER_SESSION).field(userId)) }
    }
}

private val sessionTypes get() = klass(USER_SESSION).classDef.superclassChain.map { it.descriptor }

private val activitySession = methodTarget("activitySession") {
    klass(INSTAGRAM_ACTIVITY).classDef.methods.single { it.parameterTypes.isEmpty() && it.returnType in sessionTypes }
}
