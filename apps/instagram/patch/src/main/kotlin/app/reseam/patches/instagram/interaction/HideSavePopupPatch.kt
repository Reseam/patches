// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.interaction

import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.IMAGE_URL
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.resourceId
import app.reseam.patches.instagram.core.signatureCheck

val hideSavePopup = patch(InstagramPatchStrings.hideSavePopup) {
    description(InstagramPatchStrings.hideSavePopupDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionAppearance, AppearanceSettings.hideSavePopup))

    execute {
        val popups = savedPopups.all
        val saveTaps = popups.flatMap { popup -> methods("saveTaps") { calls(popup) }.all }.distinctBy { it.ref }
        check(saveTaps.isNotEmpty()) { "Nothing shows the saved pop-up" }
        val collectionBarStub = resourceId("id", "save_to_collection_upsell_view_stub")
        val collectionBar = method("mediaHolder") {
            literals(collectionBarStub)
            flags(AccessFlags.CONSTRUCTOR)
        }.point { literal(collectionBarStub) }
            .next { invokeDirect { name("<init>"); hasParam("android.view.ViewStub") } }
            .callee("collectionBar")
        gate(AppearanceSettings.hideSavePopup) {
            popups.forEach { it.alwaysReturn() }
            method("showCollectionBar") {
                inClass(klass(collectionBar.owner))
                paramCount(2)
                param(1, Type.Int)
                returns(Type.Void)
            }.alwaysReturn()
            // Some accounts get the sheet of collections instead of the pop-up. Holding Save still opens it.
            saveTaps.forEach { saveTap ->
                saveTap.points("opensCollections") {
                    invokeVirtual { params(USER_SESSION); returns(Type.Boolean) }
                    then { opcode(Opcode.MOVE_RESULT) }
                }.forEach { captureAs("opensCollections", Type.Boolean).after { capture("opensCollections").assign(bool(false)) } }
            }
        }
    }
}

private val collectionFailure = method("collectionFailure") {
    strings("add_to_collection_failure_notification", "remove_from_collection_failure_notification")
}

private val savedPopups = methods("savedPopups") {
    inClass(klass(collectionFailure.owner))
    paramCount(3)
    param(0, Type.Activity)
    param(1, IMAGE_URL)
    returns(Type.Void)
}
