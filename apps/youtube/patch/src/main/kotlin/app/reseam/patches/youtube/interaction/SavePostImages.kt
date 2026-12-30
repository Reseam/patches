// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.commandClass
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.downloads.bindings.PostImages
import app.reseam.youtube.downloads.bindings.PostImagesFilter
import app.reseam.youtube.settings.DownloadSettings
import app.reseam.youtube.settings.YouTubeStrings

// The command resolver, and any lambda it posts, names the resolver's source file when it logs.
private val saveImageLogs = methods("save image logs") { strings("SaveImageToDeviceCommandResolver.java") }

/** Runs the command that saves an image, which [app.reseam.youtube.core.Endpoints.SAVE_IMAGE] names. */
internal val saveImageCommand = method("save image command") {
    inClass(classTarget("save image resolver") {
        saveImageLogs.all.map { it.owner }.distinct().mapNotNull(bytecode::findClass)
            .singleOrNull { resolver -> resolver.methods.any { it.parameterTypes == listOf(commandClass.descriptor, Type.Map) } }
            ?: error("The save image resolver class is missing")
    })
    params(commandClass.descriptor, Type.Map)
    returns(Type.Void)
}

val savePostImages = patch(YouTubePatchStrings.savePostImages) {
    description(YouTubePatchStrings.savePostImagesDescription)
    compatibleWith(YOUTUBE)
    dependsOn(lithoFilter)
    settings(youTubeSettings, section(YouTubeSettingsPages.Downloads, YouTubeStrings.sectionImages, DownloadSettings.savePostImages))

    execute {
        registerLithoFilter(PostImagesFilter)
        saveImageCommand.before { whenTrue(call(PostImages.saveImage, protobufBytes(param(0)))) { returnVoid() } }
    }
}
