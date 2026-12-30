// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.refs

import app.reseam.instagram.refs.bindings.User
import app.reseam.patch.Type
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.USER_SESSION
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
        User.userId.implement { returnValue(userField(param(0), "id").cast(Type.String)) }
        User.fullName.implement { returnValue(userField(param(0), "full_name").cast(Type.String)) }
        User.profilePicture.implement { returnValue(userField(param(0), "profile_pic_url").cast(Type.String)) }
        User.cachedUser.implement {
            val users = call(userCacheOf, param(0).cast(USER_SESSION)).field(usersById)
            returnValue(users.callInterface(Type.Map, "get", proto(Type.Object, Type.Object), param(1)))
        }
    }
}

private val userCached = method("userCached") { strings("UserCache getOrPut called with empty String") }

private val userCacheOf = method("userCacheOf") {
    inClass(klass(userCached.owner))
    params(USER_SESSION)
    returns(userCached.owner)
}

// The cache keeps its users by name too; it looks a new one up by id first.
private val usersById = userCached.point { field { owner(userCached.owner); type("java.util.concurrent.ConcurrentMap") } }.field("usersById")
