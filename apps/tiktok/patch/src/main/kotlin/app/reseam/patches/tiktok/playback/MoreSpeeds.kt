// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.tiktok.playback.bindings.Speeds
import app.reseam.tiktok.settings.PlaybackSettings

private const val LANDSCAPE_SPEEDS =
    "com.ss.android.ugc.aweme.feed.landscape.cell.assem.speed.LandscapeCellSpeedAssem"
private val HALF = 0.5f.toRawBits().toLong()
private val TRIPLE = 3f.toRawBits().toLong()

internal fun offerMoreSpeeds() =
    gate(PlaybackSettings.moreSpeeds) {
        speedMenus.all
            .also { check(it.size == 5) { "Expected five speed menus, found ${it.size}" } }
            .forEach { it.after { returnValue(Speeds.withMore(result.cast(Type.List))) } }
        landscapeSpeeds.forEach {
            captureAs("speeds", Type.List).after {
                capture("speeds").assign(Speeds.withMoreFastestFirst(capture("speeds")))
            }
        }
        landscapeCreated.after {
            thisObject.set(normalSpeed, Speeds.normalPosition(staticField(landscapeList)))
        }
        // TikTok names only its own speeds in the message and calls every other one 2x.
        speedMessages.all
            .also { check(it.size == 2) { "Expected two speed messages, found ${it.size}" } }
            .forEach {
                it.point { arrayWrite() }
                    .previous { opcode(Opcode.CMPG_FLOAT) }
                    .captureArgumentAs("speed", 0)
                    .next { arrayWrite() }
                    .captureArgumentAs("name", 2, Type.String)
                    .before {
                        capture("name").assign(Speeds.name(capture("speed"), capture("name")))
                    }
            }
    }

private val landscapeCreated = klass(LANDSCAPE_SPEEDS).method("<init>")

private val landscapeList =
    klass(LANDSCAPE_SPEEDS).method("onViewCreated").field("landscapeList") {
        owner(LANDSCAPE_SPEEDS)
        type(Type.List)
    }

// The position of 1x in the list, which TikTok highlights at first.
private val normalSpeed = landscapeCreated.field("normalSpeed") { type(Type.Int) }

private val landscapeSpeeds =
    methods("landscapeSpeedUsers") {
            accesses {
                owner(LANDSCAPE_SPEEDS)
                type(Type.List)
            }
        }
        .points("landscapeSpeeds") {
            opcode(Opcode.SGET_OBJECT)
            field {
                owner(LANDSCAPE_SPEEDS)
                type(Type.List)
            }
        }

private val bottomBarSpeeds =
    method("bottomBarSpeeds") {
        inClass(klass("com.ss.android.ugc.aweme.feed.bottombar.FeedBottomBarFacadeImpl"))
        params()
        returns(Type.List)
    }

private val offersTriple =
    bottomBarSpeeds
        .point { invokeStatic { returns(Type.List) } }
        .callee()
        .point { invokeStatic { returns(Type.Boolean) } }
        .callee("offersTriple")

private val speedMenus =
    methods("speedMenus") {
        calls(offersTriple)
        literals(HALF, TRIPLE)
        custom { returnType == Type.List || returnType == Type.Object }
    }

private val speedMessages =
    methods("speedMessages") {
        calls(offersTriple)
        literals(HALF, TRIPLE)
        returns(Type.Void)
    }
