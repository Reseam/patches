// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.replace
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtubecommon.lithoColorHook
import app.reseam.patches.youtubecommon.registerLithoColorHook
import app.reseam.patches.youtubecommon.registerLithoGradientHook
import app.reseam.youtube.theme.bindings.SeekbarColor

private const val LOTTIE = "com.airbnb.lottie.LottieAnimationView"
private const val LOTTIE_FACTORY_ZIP_INPUT = "java.util.zip.ZipInputStream"
private const val LOTTIE_FACTORY_STREAM = "java.io.InputStream"

val seekbarColor = patch {
    compatibleWith(YOUTUBE)
    dependsOn(lithoColorHook)

    execute {
        registerLithoColorHook(SeekbarColor.getLithoColor)
        registerLithoGradientHook(SeekbarColor.getLithoLinearGradient)

        fun color(name: String) = resources.id("color", name)?.toLong() ?: error("color/$name is missing")

        val inlinePlayed = color("inline_time_bar_played_not_highlighted_color")
        val inlineDark = color("inline_time_bar_colorized_bar_played_color_dark")
        val inlineBuffered = listOf(
            color("inline_time_bar_buffered_color"),
            color("inline_time_bar_buffered_highlighted_color"),
            color("inline_time_bar_colorized_bar_buffered_color_dark"),
        )
        val reelPlayed = color("reel_time_bar_played_color")
        val reelUnplayed = color("reel_time_bar_empty_color")
        val liveRange = color("inline_time_bar_live_seekable_range")
        val magenta = color("yt_youtube_magenta")

        fun hookResourceColor(method: MethodTarget, resourceId: Long, replacement: ExtMethod = SeekbarColor.getVideoPlayerSeekbarColor) {
            method.points("color $resourceId") {
                invoke { name("getColor"); returns(Type.Int) }
                where { methodRef?.parameterTypes?.let { it == listOf(Type.Int) || it == listOf(Type.Context, Type.Int) } == true }
                argument(1) { literal(resourceId) }
            }.all.also { check(it.isNotEmpty()) { "No color lookup for $resourceId" } }.forEach { site ->
                site.next { resultOf(Type.Int) }
                .captureAs("color", Type.Int)
                .after { capture("color").assign(call(replacement, capture("color"))) }
            }
        }

        val playerColor = method("playerSeekbarColor") {
            flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
            literals(inlinePlayed, inlineDark)
        }
        hookResourceColor(playerColor, inlinePlayed)
        hookResourceColor(playerColor, inlineDark)
        inlineBuffered.forEach { hookResourceColor(playerColor, it, SeekbarColor.getVideoPlayerUnplayedColor) }

        // The video's time bar and the colorized one.
        val unplayed = longArrayOf(0x33FFFFFFL, -0x668E8E8FL)
        val timeBarColors = method("timeBarColors") {
            flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
            params()
            literals(*unplayed)
        }
        unplayed.forEach { color ->
            timeBarColors.point("unplayed color") { literal(color) }
                .captureAs("color", Type.Int)
                .after { capture("color").assign(SeekbarColor.getVideoPlayerUnplayedColor(capture("color"))) }
        }

        val shortsColor = method("shortsSeekbarColor") {
            flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
            literals(reelPlayed)
        }
        hookResourceColor(shortsColor, reelPlayed)
        hookResourceColor(shortsColor, reelUnplayed, SeekbarColor.getVideoPlayerUnplayedColor)

        val clickedColor = method("seekbarClickedColor") {
            strings("AD_LARGE_CONTROLS")
            opcode(Opcode.CONST_HIGH16)
        }
        // Literal queries use the runtime ARGB value, including high16 shifts.
        clickedColor.point("clickedPaintColor") { literal(-65536L) }
            .captureAs("color", Type.Int)
            .after { capture("color").assign(SeekbarColor.getVideoPlayerSeekbarClickedColor(capture("color"))) }

        val brandRed = resources.id("attr", "ytStaticBrandRed")
            ?.toLong() ?: error("attr/ytStaticBrandRed is missing")
        val seekbarPaints = method("seekbarHandleColor") {
            flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
            literals(liveRange, brandRed)
        }
        hookResourceColor(seekbarPaints, liveRange)
        // The scrubber head paints with the theme's brand red when the time bar uses its accent style.
        seekbarPaints.point("scrubber brand color") {
            invokeStatic { params(Type.Context, Type.Int); returns(Type.Int) }
            argument(1) { literal(brandRed) }
        }.next { resultOf(Type.Int) }
            .captureAs("color", Type.Int)
            .after { capture("color").assign(SeekbarColor.getVideoPlayerSeekbarColor(capture("color"))) }

        val watchHistory = method("watchHistoryProgress") {
            flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            returns(Type.Void)
            paramCount(1)
            literals(-1712394514L)
            calls { owner("Landroid/widget/ProgressBar;"); name("setMax") }
        }
        watchHistory.point { literal(-1712394514L) }
            .previous { opcode(Opcode.MOVE_RESULT) }
            .captureAs("progress", Type.Boolean)
            .after { capture("progress").assign(SeekbarColor.showWatchHistoryProgressDrawable(capture("progress"))) }
        // YouTube hides the bar of a video without progress.
        watchHistory.before { whenTrue(SeekbarColor.hidesThumbnailProgress()) { param(0).assign(nullObject) } }

        val playerGradient = method("playerLinearGradient") {
            flags(AccessFlags.PUBLIC or AccessFlags.STATIC)
            params(Type.Int, Type.Int, Type.Int, Type.Int, Type.Context, Type.Int)
            returns("android.graphics.LinearGradient")
            literals(magenta)
        }
        playerGradient.point("playerGradientArray") { opcode(Opcode.FILLED_NEW_ARRAY) }
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("gradient", "[I")
            .after {
                capture("gradient").assign(
                    SeekbarColor.getPlayerLinearGradient(capture("gradient"), param(0), param(1)),
                )
            }

        val lottieClass = classTarget("lottieAnimationView") {
            bytecode.findClass(LOTTIE) ?: error("LottieAnimationView is missing")
        }
        val lottieSetAnimationInt = method("lottieSetAnimationInt") {
            inClass(lottieClass)
            flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            params(Type.Int)
            returns(Type.Void)
            calls { owner("Lcom/airbnb/lottie/LottieAnimationView;"); name("isInEditMode") }
        }
        bytecode.redirectCalls(lottieSetAnimationInt.ref, SeekbarColor.setSplashAnimationLottie)

        val lottieFactoryZip = method("lottieFactoryZip") {
            flags(AccessFlags.PUBLIC or AccessFlags.STATIC)
            params(Type.Context, LOTTIE_FACTORY_ZIP_INPUT, Type.String)
            strings("Unable to parse composition", " however it was not found in the animation.")
            custom { returnType.startsWith("L") }
        }
        val lottieFactoryClass = classTarget("lottieCompositionFactory") {
            bytecode.findClass(lottieFactoryZip.owner) ?: error("Lottie composition factory is missing")
        }
        val lottieFactoryFromJson = method("lottieFactoryFromJson") {
            inClass(lottieFactoryClass)
            flags(AccessFlags.PUBLIC or AccessFlags.STATIC)
            params(LOTTIE_FACTORY_STREAM, Type.String)
            callsMethod { "Ljava/util/concurrent/Callable;" in parameterTypes }
        }
        val lottieSetAnimationStream = method("lottieSetAnimationStream") {
            inClass(lottieClass)
            params(lottieFactoryFromJson.returnType)
            returns(Type.Void)
            custom { name != lottieSetAnimationInt.name }
        }

        lottieClass.addMethod("patch_setAnimation", "(I)V") {
            thisObject.call(lottieSetAnimationInt, param(0))
            returnVoid()
        }
        lottieClass.addMethod("patch_setAnimation", "(Ljava/io/InputStream;Ljava/lang/String;)V") {
            val composition = call(lottieFactoryFromJson, param(0), param(1))
            thisObject.call(lottieSetAnimationStream, composition)
            returnVoid()
        }
    }
}
