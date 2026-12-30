// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patch.settings.valueOf
import app.reseam.patch.skipWhen
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.FUNCTION1
import app.reseam.patches.x.core.MODIFIER
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.captureArguments
import app.reseam.patches.x.core.capturedArguments
import app.reseam.patches.x.core.modifierCompanion
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.xSettings
import app.reseam.x.compose.bindings.BioText
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val selectBioText = patch(XPatchStrings.selectBioText) {
    description(XPatchStrings.selectBioTextDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.selectBioText))

    execute {
        val showMore = stringId("note_tweet_show_more_button")
        val drawBio = method("drawBio") {
            literals(showMore)
            params(Type.Int, COMPOSER, MODIFIER, Type.String, Type.List, FUNCTION1)
        }
        BioText.invoke.implement {
            call(
                drawBio, int(0), param(0).cast(COMPOSER),
                thisObject.fieldOfType(Type.Object).cast(MODIFIER), thisObject.fieldOfType(Type.String),
                thisObject.fieldOfType(Type.List), thisObject.fieldOfType(FUNCTION1),
            )
            returnValue(staticField(unitInstance))
        }
        val profileBio = method("profileBio") {
            calls(drawBio)
            calls { name("getEntities") }
        }
        val bio = profileBio.point { calls(drawBio) }.captureArguments(drawBio)
        bio.before {
            whenTrue(valueOf(ProfileSettings.selectBioText)) {
                val arguments = capturedArguments(drawBio)
                val composer = arguments[1]
                val content = newInstance(
                    BioText.descriptor, "(${Type.Object}${Type.String}${Type.List}$FUNCTION1)V", *arguments.drop(2).toTypedArray(),
                )
                call(
                    selectionContainer, call(rememberSelection, composer), staticField(modifierCompanion),
                    call(composableLambda, int(BIO_COMPOSITION_KEY), content, composer), composer, int(0), int(0),
                )
            }
        }
        bio.skipWhen { valueOf(ProfileSettings.selectBioText) }
    }
}

private const val BIO_COMPOSITION_KEY = 0x72657365

private val selectionOwner = method("bindSelection") {
    strings(SELECTION_BOUND_TWICE)
}.point { string(SELECTION_BOUND_TWICE) }.previous { field { } }.field("selectionOwner")

private const val SELECTION_BOUND_TWICE =
    "A SelectionState can only be bound to one SelectionContainer. Please use rememberSelectionState() to create a unique state for each container."

private val rememberSelection = method("rememberSelection") {
    params(COMPOSER)
    returns(selectionOwner.owner)
}

private val selectionContainer = method("selectionContainer") {
    params(selectionOwner.owner, MODIFIER, composableLambda.returnType, COMPOSER, Type.Int, Type.Int)
}

private val composableLambda = method("composableLambda") { params(Type.Int, "kotlin.Function", COMPOSER) }
