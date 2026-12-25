// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.ref
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.misc.bindings.LayoutExperiments
import app.reseam.youtube.settings.AdvancedSettings
import app.reseam.youtube.settings.YouTubeStrings

val disableLayoutExperiments = patch(YouTubePatchStrings.disableLayoutExperiments) {
    description(YouTubePatchStrings.disableLayoutExperimentsDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Advanced, YouTubeStrings.sectionLayout, AdvancedSettings.disableLayoutExperiments))

    execute {
        bytecode.redirectCalls("org.chromium.net.UrlRequest\$Builder", "addHeader", LayoutExperiments.addHeader)

        // A request whose body is built before its headers carries the same state in the body's client info.
        val body = methods("request body") { inClass(request); accesses { owner(CLIENT_INFO) } }
            .points("config info") { opcode(Opcode.IPUT_OBJECT); field { owner(CLIENT_INFO) } }.all
            .single { it.field().ref.fieldType != STRING }
        val configInfo = klass(body.field().ref.fieldType)
        body.captureAs("configInfo", configInfo.descriptor).before {
            whenEnabled(AdvancedSettings.disableLayoutExperiments) {
                val reported = LayoutExperiments.withoutExperimentState(protobufBytes(capture("configInfo")))
                capture("configInfo").assign(parseProtobuf(configInfo, "config info", reported))
            }
        }
    }
}

private const val CLIENT_INFO = "com.google.protos.youtube.api.innertube.InnertubeContext\$ClientInfo"
private const val STRING = "Ljava/lang/String;"

private val request = classTarget("request") {
    bytecode.findClass(method("experiment state headers") { strings("X-Youtube-Cold-Config-Data") }.owner) ?: error("The request class is missing")
}
