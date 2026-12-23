// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.video.speed

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patch.types.MethodRef
import app.reseam.patch.types.NewField
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.disableBooleanFeature
import app.reseam.patches.youtube.internal.hookLithoText
import app.reseam.patches.youtube.internal.lithoRecyclerViewBinder
import app.reseam.patches.youtube.internal.lithoTextHook
import app.reseam.patches.youtube.internal.playbackRateSetter
import app.reseam.patches.youtube.internal.videoInformationHook
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.speed.bindings.CustomPlaybackSpeed
import app.reseam.youtube.speed.bindings.PlaybackSpeedMenuFilter

/** YouTube's old speed menu, which builds its list from the speed values it is given. */
internal val oldPlaybackSpeedMenu = method("old playback speed menu") {
    strings("menu_item_playback_speed")
    paramCount(2)
    param(1, Type.Int)
    custom { parameterTypes[0].startsWith("[L") }
}

private val oldPlaybackSpeedMenuClass = classTarget("old playback speed menu class") {
    bytecode.findClass(oldPlaybackSpeedMenu.owner) ?: error("The old playback speed menu class is missing")
}

// Older releases predate server-provided playback speed limits.
private const val SERVER_SIDE_MAX_SPEED = 45719140L

private val speedArrayGenerator = method("playback speed array generator") {
    flags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramCount(1)
    custom { parameterTypes[0].startsWith("L") }
    custom { returnType.startsWith("[L") }
    strings("0.0#")
}

private val speedArray = speedArrayGenerator.point("original playback speed array") {
    field { type("[F") }
}

private val serverSpeedCount = speedArrayGenerator
    .point("server playback speed count") { invokeInterface { name("size"); returns(Type.Int) } }
    .next { resultOf(Type.Int) }

private val generatedSpeedCount = speedArrayGenerator.point("generated playback speed count") { literal(7) }

private val tapAndHoldSpeed = method("tap and hold playback speed") {
    name("run")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns(Type.Void)
    params()
    literals(2.0f.toRawBits().toLong())
    calls(MethodRef("Landroid/os/Handler;", "removeCallbacks", "(Ljava/lang/Runnable;)V"))
}

private val tapAndHoldSpeedLiteral = tapAndHoldSpeed.point("tap and hold speed literal") {
    opcode(Opcode.CONST_HIGH16)
    literal((2.0f.toRawBits()).toLong())
}.captureAs("tapSpeed", Type.Float)

private val tapAndHoldComparisons = tapAndHoldSpeed.points("tap and hold speed comparison") {
    opcode(Opcode.CMPL_FLOAT)
}

val customPlaybackSpeed = patch(YouTubePatchStrings.customPlaybackSpeed) {
    description(YouTubePatchStrings.customPlaybackSpeedDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings, videoInformationHook, lithoFilter, lithoTextHook)
    settings(
        youTubeSettings,
        section(
            YouTubeSettingsPages.Video,
            YouTubeStrings.sectionPlaybackSpeed,
            VideoSettings.customPlaybackSpeedMenu,
            VideoSettings.restoreOldPlaybackSpeedMenu,
            VideoSettings.customPlaybackSpeeds,
            VideoSettings.playbackSpeedTapAndHold,
        ),
    )

    execute {
        playbackRateSetter.point("minimum playback speed") {
            opcode(Opcode.CONST_HIGH16)
            literal((0.25f.toRawBits()).toLong())
        }.captureAs("minimum", Type.Float).after {
            capture("minimum").assign(staticField(CustomPlaybackSpeed.minimumSpeed))
        }
        playbackRateSetter.point("maximum playback speed") {
            opcode(Opcode.CONST_HIGH16)
            literal((4.0f.toRawBits()).toLong())
        }.captureAs("maximum", Type.Float).after {
            capture("maximum").assign(staticField(CustomPlaybackSpeed.maximumSpeed))
        }
        disableBooleanFeature(SERVER_SIDE_MAX_SPEED)

        // The old speed menu lists the custom speeds: an empty server list makes YouTube generate
        // its own, which then takes its length and values from the custom array.
        serverSpeedCount.captureAs("serverSpeeds", Type.Int).after { capture("serverSpeeds").assign(int(0)) }
        generatedSpeedCount.captureAs("generatedSpeeds", Type.Int).after {
            capture("generatedSpeeds").assign(CustomPlaybackSpeed.customPlaybackSpeedCount())
        }
        speedArray.captureAs("playbackSpeeds", "[F").after {
            capture("playbackSpeeds").assign(staticField(CustomPlaybackSpeed.customPlaybackSpeeds))
        }

        val menuType = oldPlaybackSpeedMenuClass.descriptor
        oldPlaybackSpeedMenuClass.classDef.addField(
            NewField(
                name = "INSTANCE",
                fieldType = menuType,
                accessFlags = (AccessFlags.PUBLIC or AccessFlags.STATIC).toUInt(),
                initialValue = null,
            ),
        )
        val menuInstance = field(menuType, "INSTANCE", menuType)
        oldPlaybackSpeedMenu.before { setStatic(menuInstance, thisObject) }
        val unavailableMessage = requireNotNull(resources.id("string", "varispeed_unavailable_message")) {
            "string/varispeed_unavailable_message is missing"
        }.toLong()
        val showOldMenu = method("show old playback speed menu") {
            inClass(oldPlaybackSpeedMenuClass)
            literals(unavailableMessage)
        }
        CustomPlaybackSpeed.openOldPlaybackSpeedMenu.implement {
            val menu = staticField(menuInstance)
            whenNotNull(menu) { menu.call(showOldMenu) }
            returnVoid()
        }

        tapAndHoldSpeedLiteral.after {
            capture("tapSpeed").assign(CustomPlaybackSpeed.getTapAndHoldSpeed())
        }
        tapAndHoldComparisons.forEach {
            captureAs("comparison", Type.Int).after {
                capture("comparison").assign(CustomPlaybackSpeed.compareToTapAndHoldSpeed(capture("comparison")))
            }
        }
        // The server draws the label over the player; the one on the seekbar is the app's own.
        hookLithoText(CustomPlaybackSpeed.onLithoTextLoaded)
        val tapAndHoldLabel = requireNotNull(resources.id("string", "speedmaster_edu_text")) {
            "string/speedmaster_edu_text is missing"
        }.toLong()
        replaceTapAndHoldLabel(tapAndHoldLabel)
        speedUpShorts()

        lithoRecyclerViewBinder.before {
            CustomPlaybackSpeed.onFlyoutMenuCreate(param(1))
        }
        registerLithoFilter(PlaybackSpeedMenuFilter)
    }
}

private fun replaceTapAndHoldLabel(label: Long) {
    methods("tap and hold speed labels") { literals(label) }.points("tap and hold speed label") {
        invokeVirtual { name("getString"); params(Type.Int); returns(Type.String) }
        argument(1) { literal(label) }
    }.forEach {
        next { resultOf(Type.String) }.captureAs("label").after {
            capture("label").assign(CustomPlaybackSpeed.tapAndHoldLabel(capture("label")))
        }
    }
}

// Holding a Short has its own speed and labels. Older releases only open the Short's menu.
private fun PatchRuntime.speedUpShorts() {
    val chip = resources.id("string", "reel_speedmaster_indicator_text")?.toLong() ?: return
    val hint = resources.id("string", "shorts_speedmaster_edu_lock_text")?.toLong() ?: error("string/shorts_speedmaster_edu_lock_text is missing")
    replaceTapAndHoldLabel(chip)
    method("Shorts hold hint") { literals(hint) }.point("Shorts hold hint text") {
        invokeVirtual { owner(TEXT_VIEW); name("setText"); params(Type.Int) }
    }.captureArgumentAs("hint", 0, TEXT_VIEW).after { CustomPlaybackSpeed.onShortsHoldHint(capture("hint")) }
    method("Shorts hold speed") { literals(SHORTS_HOLD_LOG_ID, 2.0f.toRawBits().toLong()) }.point("Shorts hold speed literal") {
        opcode(Opcode.CONST_HIGH16)
        literal(2.0f.toRawBits().toLong())
    }.captureAs("holdSpeed", Type.Float).after { capture("holdSpeed").assign(CustomPlaybackSpeed.getTapAndHoldSpeed()) }
}

private const val TEXT_VIEW = "android.widget.TextView"
private const val SHORTS_HOLD_LOG_ID = 307700L
