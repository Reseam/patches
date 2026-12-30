// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.spaces

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.FUNCTION0
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.userIdType
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.SpacesSettings
import app.reseam.x.settings.XStrings

val customizeSpaces = patch(XPatchStrings.customizeSpaces) {
    description(XPatchStrings.customizeSpacesDescription)
    compatibleWith(X)
    settings(
        xSettings,
        section(
            XSettingsPages.Media,
            XStrings.sectionSpaces,
            SpacesSettings.hideSpacesSharedPosts,
            SpacesSettings.hideSpacesReactions,
            SpacesSettings.hideSpacesComments,
        ),
    )

    execute {
        val sharedBy = method("spacesSharedBy") { literals(stringId("spaces_shared_by")) }
        val sharedPosts = method("spacesSharedPosts") {
            inClass(klass(sharedBy.owner))
            param(1, Type.String)
            param(2, userIdType)
            hasParam(COMPOSER)
        }
        gate(SpacesSettings.hideSpacesSharedPosts) {
            sharedPosts.alwaysReturn()
        }
        gate(SpacesSettings.hideSpacesReactions) {
            controls.point { string(REACT_BUTTON) }
                .next { invokeStatic { hasParam(FUNCTION0); hasParam(COMPOSER); returns(Type.Void) } }
                .skip()
        }
        // X leaves out the button of a Space without comments.
        gate(SpacesSettings.hideSpacesComments) {
            controls.before { paramOfType(FUNCTION0).assign(nullObject) }
        }
    }
}

private const val REACT_BUTTON = "reactButtonAlpha"

private val controls = method("spacesControls") { strings(REACT_BUTTON) }
