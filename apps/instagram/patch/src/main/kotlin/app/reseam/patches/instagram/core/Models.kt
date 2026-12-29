// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.core

import app.reseam.patch.ClassTarget
import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method

val mediaModel = model("mediaModel", "XDTMediaDict")
val userModel = model("userModel", "XDTUserDict")
val reelsConfig = klass(REELS_CONFIG)

val userId = klass(USER_SESSION).field("userId")

private val mediaFieldReader = fieldReader("mediaFieldReader", mediaModel)
private val userFieldReader = fieldReader("userFieldReader", userModel)

fun CodeScope.mediaField(media: ValueRef, graphqlName: String): ValueRef =
    media.cast(mediaModel.descriptor).call(mediaFieldReader, int(graphqlName.hashCode()))

fun CodeScope.userField(user: ValueRef, graphqlName: String): ValueRef =
    user.cast(userModel.descriptor).call(userFieldReader, int(graphqlName.hashCode()))

// Other classes carry the type name too; only the model holds a live tree.
private fun model(label: String, graphqlType: String) = klass(label) {
    strings(graphqlType)
    hasInstanceField("com.instagram.pando.livetree.LiveTreeJNI")
}

private fun fieldReader(label: String, model: ClassTarget) = method(label) {
    inClass(model)
    params(Type.Int)
    returns(Type.Object)
}
