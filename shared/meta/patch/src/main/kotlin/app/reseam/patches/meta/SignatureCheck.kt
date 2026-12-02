// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.meta

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.ReseamPatch
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

fun signatureCheckFor(app: CompatiblePackage): ReseamPatch = patch(MetaPatchStrings.signatureCheck) {
    description(MetaPatchStrings.signatureCheckDescription)
    compatibleWith(app)

    execute {
        // The check guards Meta-only providers, permissions and intents against every other app on
        // the device, so only the patched app's own identity skips it.
        signatureCheck.before {
            whenEqual(param(0).field(appIdentityUid), callStatic("android.os.Process", "myUid", "()I")) { returnTrue() }
        }
    }
}

private val signatureCheckClass = klass("signatureCheckClass") {
    strings("The provider for uri '", "' is not trusted: ")
}

private val appIdentity = klass("appIdentity") { strings("AppIdentity{uid=") }

private val signatureCheck = method("signatureCheck") {
    inClass(signatureCheckClass)
    params(appIdentity.descriptor, Type.Boolean)
    returns(Type.Boolean)
}

private val appIdentityUid = appIdentity.method("toString")
    .point { string("AppIdentity{uid=") }
    .next { opcode(Opcode.IGET) }
    .field("appIdentityUid")
