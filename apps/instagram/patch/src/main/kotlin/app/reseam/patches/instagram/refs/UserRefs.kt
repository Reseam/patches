// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.refs

import app.reseam.instagram.refs.bindings.User
import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.mediaField
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.core.userField

val userRefs = patch {
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)

    execute {
        User.fromMedia.implement {
            whenNotNull(param(0)) {
                returnValue(mediaField(param(0), "user"))
            }
            returnNull()
        }
        User.username.implement {
            whenNotNull(param(0)) {
                returnValue(userField(param(0), "username").cast(Type.String))
            }
            returnNull()
        }
    }
}
