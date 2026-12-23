// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.shorts

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.invoke
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.getPlaybackSpeedMethod
import app.reseam.patches.youtube.internal.mainActivityHook
import app.reseam.patches.youtube.internal.overrideBooleanFeature
import app.reseam.patches.youtube.internal.setPlaybackSpeedMethod
import app.reseam.youtube.settings.ShortsSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.shorts.bindings.HoldToSpeedUp

private const val HOLD_TO_SPEED_UP = 45751092L
private const val HOLD_EDGE_WIDTH = 45751590L

// YouTube's choices for a hold: speed up at the edges, open the menu elsewhere.
private const val SPEED_UP = 1

val holdToSpeedUpShorts = patch(YouTubePatchStrings.holdToSpeedUpShorts) {
    description(YouTubePatchStrings.holdToSpeedUpShortsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings, mainActivityHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Shorts, YouTubeStrings.sectionShorts, ShortsSettings.holdToSpeedUpShorts))

    execute {
        val action = holdAction.all.singleOrNull()
        if (action != null) {
            overrideBooleanFeature(HOLD_TO_SPEED_UP, HoldToSpeedUp.isAvailable)
            gate(ShortsSettings.holdToSpeedUpShorts) {
                action.before { returnValue(int(SPEED_UP)) }
            }
        } else {
            playbackConstructor.after { HoldToSpeedUp.setPlayback(thisObject) }
            HoldToSpeedUp.speed.implement { returnValue(param(0).cast(getPlaybackSpeedMethod.owner).call(getPlaybackSpeedMethod)) }
            HoldToSpeedUp.setSpeed.implement {
                param(0).cast(setPlaybackSpeedMethod.owner).call(setPlaybackSpeedMethod, param(1))
                returnVoid()
            }
            openMenuOnHold.all.forEach { hold ->
                hold.point("open the Short's menu") { invokeInterface { params(); returns(Type.Void) } }
                    .before { whenTrue(HoldToSpeedUp.start()) { returnVoid() } }
            }
        }
    }
}

/** What holding a Short at a position does. */
private val holdAction = methods("Shorts hold action") {
    literals(HOLD_EDGE_WIDTH)
    params("android.view.MotionEvent")
    returns(Type.Int)
}

// Older releases have no choice: their touch listeners open the menu and log the hold with the class that follows the touch.
private const val HOLD_LOG_ID = 134942L
private const val POINT = "Landroid/graphics/PointF;"

private val holdLogs = methods("Shorts hold logs") {
    literals(HOLD_LOG_ID)
    params()
    returns(Type.Void)
}

private val shortsTouch = classTarget("Shorts touch") {
    holdLogs.all.mapNotNull { bytecode.findClass(it.owner) }.single { log -> log.instanceFields.any { it.fieldType == POINT } }
}

private val logHold = method("log Shorts hold") {
    inClass(shortsTouch)
    literals(HOLD_LOG_ID)
}

private val openMenuOnHold = methods("open the Short's menu on hold") {
    name("onLongPress")
    calls(logHold)
}

private val playbackConstructor = method("playback constructor") {
    inClass(classTarget("playback") { bytecode.findClass(setPlaybackSpeedMethod.owner) ?: error("The playback class is missing") })
    name("<init>")
}
