// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.core

import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldOfType
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private val signedOutProfile = klass("com.ss.android.ugc.aweme.unlogin.UnloginSignUpFragment")

internal val signedOutProfileViewCreated = signedOutProfile.method("onViewCreated")

// The signed-out profile's ≡ opens Settings and privacy; its id is the one compared just before
// that route. The id's resource name is obfuscated, so only the comparison identifies it.
internal val signedOutMenuId =
    signedOutProfile
        .method("onClick")
        .point { string("//setting") }
        .previous { opcode(Opcode.CONST) }

internal val isDarkMode = method("isDarkMode") {
    stringsStartingWith("Do not use application get them Settings")
}

private val navBar = klass("com.bytedance.tux.navigation.TuxNavBar")

internal val setNavActions = navBar.method("setNavActions")

private val navActions =
    classTarget("navActions") {
        bytecode.findClass(setNavActions.parameterTypes.single())
            ?: error("The nav bar's actions class is missing")
    }

// Which list is the start and which the end does not matter: ≡ is found by its key in either.
internal fun navActionList(index: Int) =
    fieldTarget("navActionList$index") {
        val lists = navActions.classDef.instanceFields.filter { it.fieldType == Type.List }
        check(lists.size == 2) { "The nav bar's actions have ${lists.size} lists" }
        lists[index].ref
    }

// Where the nav bar turns a view action into its child; it takes the view action class.
private val viewActionChild =
    method("viewActionChild") {
        inClass(navBar)
        flags(AccessFlags.STATIC)
        returns(Type.View)
    }

internal val viewAction =
    classTarget("viewAction") {
        bytecode.findClass(viewActionChild.parameterTypes.single())
            ?: error("The nav bar's view action class is missing")
    }

internal val navAction =
    classTarget("navAction") {
        viewAction.classDef.superclass?.let(bytecode::findClass)
            ?: error("The nav bar's action class is missing")
    }

internal val navActionKey = navAction.fieldOfType(Type.Object)
internal val viewActionView = viewAction.fieldOfType(Type.View)
internal val viewActionKeepsParams = viewAction.fieldOfType(Type.Boolean)
