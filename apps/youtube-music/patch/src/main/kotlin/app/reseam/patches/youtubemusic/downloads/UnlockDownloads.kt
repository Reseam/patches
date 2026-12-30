// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.downloads

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubecommon.videoIdGetter
import app.reseam.patches.youtubecommon.videoStageEventConstructor
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.menuItems
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.patches.youtubemusic.misc.spoofVideoStreams
import app.reseam.patches.youtubespoof.answerAllowedDownloads
import app.reseam.patches.youtubespoof.answerRefusedDownloads
import app.reseam.patches.youtubespoof.answerRefusedOfflineStates
import app.reseam.patches.youtubespoof.requestStreamsInPieces
import app.reseam.youtubemusic.downloads.bindings.OfflineUpsell
import app.reseam.youtubemusic.downloads.bindings.PremiumSheet
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val INTERACTION_LOGGER = "com.google.android.libraries.youtube.logging.interaction_logger"
private const val ENDPOINT_TAG = "com.google.android.libraries.youtube.innertube.endpoint.tag"
private const val ELEMENT_EXTENSION = 172660663L
private const val DOWNLOAD_STREAM_CONFIG = 3
private const val JAVA_KEY = "java.security.Key"

val unlockDownloads = patch(YouTubeMusicPatchStrings.unlockDownloads) {
    description(YouTubeMusicPatchStrings.unlockDownloadsDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(spoofVideoStreams)
    settings(
        youTubeMusicSettings,
        section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionDownloads, YouTubeMusicSettings.unlockDownloads),
    )

    execute {
        answerRefusedDownloads(YouTubeMusicSettings.unlockDownloads)
        // YouTube Music's own offline URLs answer a plain download with 403.
        answerAllowedDownloads(YouTubeMusicSettings.unlockDownloads)
        answerRefusedOfflineStates(YouTubeMusicSettings.unlockDownloads)
        requestStreamsInPieces(YouTubeMusicSettings.unlockDownloads)
        val upsellVideoId = offlineUpsellCommand.reserveLocal("upsellVideoId", Type.String)
        val upsellPlaylistId = offlineUpsellCommand.reserveLocal("upsellPlaylistId", Type.String)
        PremiumSheet.elementBytes.implement {
            whenInstanceOf(param(0), element.descriptor) {
                returnValue(protobufBytes(param(0).cast(element.descriptor).field(elementRenderer)))
            }
            returnNull()
        }
        videoStageEventConstructor.before {
            whenNotNull(param(1)) { PremiumSheet.onVideoChanged(param(1).call(videoIdGetter)) }
        }
        gate(YouTubeMusicSettings.unlockDownloads) {
            menuItems.before { PremiumSheet.onMenuOpened(protobufBytes(param(0))) }
            resolveCommand.before {
                whenNotNull(param(0)) {
                    val download = PremiumSheet.downloadInstead(protobufBytes(param(0)), param(1))
                    whenNotNull(download) { param(0).assign(parseProtobuf(command, "command", download)) }
                }
            }
            // Without a player config the downloader's data source falls back to the playing video's, which can
            // make it post ustreamer requests that the server refuses for another video's streams.
            downloadStream.before {
                val config = paramOfType(downloadStream.parameterTypes[DOWNLOAD_STREAM_CONFIG])
                whenNull(config) { config.assign(staticField(defaultPlayerConfig)) }
            }
            // A download item carries an upsell for free accounts; an entitled account's upsell downloads what
            // the item's tag names. A song menu's tag names no video, so a song's upsell supplies it.
            offlineUpsellParams.captureAs("params", Type.String).after {
                local(upsellVideoId).assign(OfflineUpsell.videoId(capture("params")))
                local(upsellPlaylistId).assign(OfflineUpsell.playlistId(capture("params")))
            }
            offlineUpsellCommand.point { string(INTERACTION_LOGGER) }
                .next { invokeVirtual { returns(Type.Boolean); params() } }
                .next { resultOf(Type.Boolean) }
                .captureAs("entitled", Type.Boolean)
                .after { capture("entitled").assign(bool(true)) }
            offlineUpsellCommand.point { string(ENDPOINT_TAG) }
                .next { resultOf(Type.Object) }
                .captureAs("tag", Type.Object)
                .after {
                    whenNotNull(local(upsellVideoId)) { capture("tag").assign(local(upsellVideoId)) }
                    // Without a tag nothing downloads; a text tag names no playlist, so the upsell's is taken below.
                    whenNull(capture("tag")) { capture("tag").assign(local(upsellPlaylistId)) }
                }
            // A playlist's or album's tag names no playlist either; its upsell does.
            offlineUpsellCommand.point { string(ENDPOINT_TAG) }
                .next { invokeStatic { params(Type.Object); returns(Type.String) } }
                .next { invokeStatic { params(Type.Object); returns(Type.String) } }
                .next { resultOf(Type.String) }
                .captureAs("playlistId", Type.String)
                .after { whenNull(capture("playlistId")) { capture("playlistId").assign(local(upsellPlaylistId)) } }
        }
    }
}

// Every command the app runs passes here, a list's one by one.
private val resolveCommand = method("resolve command") {
    strings("internalResolveCommand", "Unknown command not resolved %s")
    hasParam(Type.Map)
    returns(Type.Void)
}

internal val command = classTarget("command") {
    bytecode.findClass(resolveCommand.parameterTypes[0]) ?: error("The command class is missing")
}

private val elementExtension = method("element extension") {
    name("<clinit>")
    literals(ELEMENT_EXTENSION)
}

private val elementMessage = elementExtension.point("element message") {
    opcode(Opcode.SGET_OBJECT)
}.field("element message default")

// What a tap in a server-drawn view comes from: the view's whole element.
private val element = klass("element") {
    hasInstanceField("[B")
    hasInstanceField(elementMessage.type)
}

private val elementRenderer = fieldTarget("element renderer") {
    val elementClass = bytecode.findClass(element.descriptor) ?: error("The element class is missing")
    elementClass.instanceFields.single { it.fieldType == elementMessage.type }.ref
}

private val offlineUpsellRequest = klass("offline upsell request") { strings("ypc/get_offline_upsell") }

private val offlineUpsellCommand = method("offline upsell command") {
    calls(offlineUpsellRequest.method("<init>"))
    hasParam(Type.Map)
}

internal val offlineUpsellParams = offlineUpsellCommand.point("offline upsell params") {
    opcode(Opcode.IGET_OBJECT)
    field { type(Type.String) }
}

private val downloader = klass("offline downloader") {
    strings("Downloader")
    hasInstanceField(JAVA_KEY)
}

// Fetches one stream of a download: (stream, start, length, player config, ...).
private val downloadStream = method("download stream") {
    inClass(downloader)
    returns(Type.Void)
    paramCount(7)
    param(1, Type.Long)
    param(2, Type.Long)
    hasParam(Type.String)
}

private val defaultPlayerConfig = fieldTarget("default player config") {
    val config = downloadStream.parameterTypes[DOWNLOAD_STREAM_CONFIG]
    val configClass = bytecode.findClass(config) ?: error("The player config class is missing")
    configClass.staticFields.single { it.fieldType == config }.ref
}
