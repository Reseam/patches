// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels

import app.reseam.instagram.navigation.bindings.EdgeToEdge
import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.INTEGER
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.internal.applyBarStyle

val reelsSeekBar = patch(InstagramPatchStrings.reelsSeekBar) {
    description(InstagramPatchStrings.reelsSeekBarDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Playback, PlaybackSettings.seekBarOnEveryReel))

    execute {
        val checks = lengthChecks.all.filter { it.owner != seekBarConfig.descriptor }.also { check(it.isNotEmpty()) { "Nothing checks how long a reel is" } }
        gate(PlaybackSettings.seekBarOnEveryReel) {
            longEnoughForBar.alwaysReturn(true)
            barWaitsForTouch.alwaysReturn(false)
            navigationBarSized.before { param(3).assign(EdgeToEdge.paddingInReels(param(0), param(3))) }
            checks.forEach { check ->
                check.points("shortestReel") { field { owner(seekBarConfig.descriptor); type(Type.Long) } }.all.forEach { shortest ->
                    shortest.captureAs("shortest").after { capture("shortest").assign(long(0)) }
                }
            }
        }
    }
}

private val longEnoughForBar = method("longEnoughForBar") {
    literals(10L, 15L)
    params(USER_SESSION, Type.Long, Type.Boolean, Type.Boolean)
    returns(Type.Boolean)
}

// Short Reels that can be scrubbed get their bar only once a finger drags on them.
private val barWaitsForTouch = method("barWaitsForTouch") {
    inClass(klass(longEnoughForBar.owner))
    calls { params(USER_SESSION, Type.Long, Type.Boolean); returns(Type.Boolean) }
    params(USER_SESSION, Type.Long, Type.Boolean)
    returns(Type.Boolean)
}

private val seekBar = klass("seekBar") { strings("ClipsScrubberExpandedTouchViewError") }

// A bar that exists is still hidden, and does not take touches, on Reels shorter than the lengths kept here.
private val seekBarConfig = classTarget("seekBarConfig") {
    val shortestReel = methods("touchAreaShown") { inClass(seekBar); returns(Type.Boolean); paramCount(1) }.points("shortestReel") { field { type(Type.Long) } }
    klass(shortestReel.all.map { it.field().owner }.distinct().single()).classDef
}

private val lengthChecks = methods("lengthChecks") {
    accesses { owner(seekBarConfig.descriptor); type(Type.Long) }
    returns(Type.Boolean)
}

private val navigationBarSized = method("navigationBarSized") {
    inClass(klass(applyBarStyle.owner))
    paramCount(5)
    param(0, Type.Activity)
    param(1, USER_SESSION)
    param(3, INTEGER)
    param(4, Type.Int)
}
