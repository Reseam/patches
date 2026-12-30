// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patches.tiktok.core.AWEME
import app.reseam.tiktok.playback.bindings.Speeds

private const val FEED = "com.ss.android.ugc.aweme.feed"
private const val LANDSCAPE_HOLD =
    "$FEED.landscape.cell.assem.speed.LandscapeLongPressSpeedPlayAssem\$onViewCreated\$1"
private val DOUBLE = 2f.toRawBits().toLong()

internal fun changeHoldSpeed() {
    holdMethods.forEach { methods ->
        methods
            .points("holdSpeed") { literal(DOUBLE) }
            .forEach {
                captureAs("speed", Type.Float).after { capture("speed").assign(Speeds.hold()) }
            }
    }
    showHoldLabel.before { Speeds.nameHold(thisObject) }
}

private val holdEvent =
    method("holdEvent") {
        strings("pull_down", "need_guide", "current_speed")
        hasParam(AWEME)
    }

private val showHoldLabel =
    holdEvent
        .point {
            invokeVirtual {
                params()
                returns(Type.Void)
            }
        }
        .callee("showHoldLabel")

// Some accounts can lock the hold speed, and see this hint instead of the label.
private val showLockHint =
    holdEvent.point { invokeInterface { params(Type.Float, Type.Boolean) } }.callee("showLockHint")

private val lockHint = klass("lockHint") { implements(showLockHint.owner) }

private val holdMethods =
    listOf(
        klass("$FEED.longvideo.edgespeedup.EdgeSpeedupAssem").methods { literals(DOUBLE) },
        klass(LANDSCAPE_HOLD).methods { literals(DOUBLE) },
        lockHint.methods {
            params(Type.Float, Type.Boolean)
            literals(DOUBLE)
        },
        methods("olderLandscapeHold") {
            calls(showHoldLabel)
            literals(DOUBLE)
        },
    )
