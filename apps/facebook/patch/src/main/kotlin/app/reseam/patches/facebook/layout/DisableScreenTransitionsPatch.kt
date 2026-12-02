// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.layout

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.InterfaceSettings
import app.reseam.facebook.ui.bindings.Transitions
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val disableScreenTransitions = patch(FacebookPatchStrings.disableScreenTransitions) {
    description(FacebookPatchStrings.disableScreenTransitionsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Appearance, FacebookStrings.sectionInterface, InterfaceSettings.disableTransitions))

    execute {
        setCustomAnimations.before {
            (0..3).forEach { param(it).assign(Transitions.animation(param(it))) }
        }
        tabSlideDuration.redirectTo(Transitions.setDuration)
        menuPanelSnap.before { param(2).assign(Transitions.animate(param(2))) }
    }
}

// androidx's FragmentTransaction, under Redex names: the four animations every fragment change plays.
private val setCustomAnimations = method("setCustomAnimations") {
    inClass(klass("fragmentTransaction") { strings("commit already called") }, inherited = true)
    params(Type.Int, Type.Int, Type.Int, Type.Int)
    returns(Type.Void)
}

// Slides the old and new tab past each other.
private val tabSlideDuration = method("tabSelection") { strings(", visibleTabTags size: ") }
    .point { invokeVirtual { owner("android.view.ViewPropertyAnimator"); name("setDuration") } }

// Scrolls to the Menu panel on accounts with the Menu beside the tabs.
private val menuPanelSnap = method("menuPanelSnap") {
    strings("SlidingPanelScrollView.snapToPanel")
    params(Type.String, Type.String, Type.Boolean)
}

