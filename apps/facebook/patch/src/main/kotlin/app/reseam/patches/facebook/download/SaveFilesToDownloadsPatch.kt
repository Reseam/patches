// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.download

import app.reseam.facebook.download.bindings.Downloads
import app.reseam.facebook.settings.DownloadSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val REQUEST = "android.app.DownloadManager\$Request"

val saveFilesToDownloads = patch(FacebookPatchStrings.saveFilesToDownloads) {
    description(FacebookPatchStrings.saveFilesToDownloadsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Advanced, FacebookStrings.sectionDownloads, DownloadSettings.filesToDownloads))

    execute {
        fileDownload
            .point { invokeVirtual { owner(REQUEST); name("setTitle") } }
            .captureArgumentAs("title", 1)
            .next { invokeVirtual { owner("android.app.DownloadManager"); name("enqueue") } }
            .captureArgumentAs("request", 1)
            .before { Downloads.toPublicDownloads(capture("request"), capture("title")) }
    }
}

// Downloads a file attached to a post, a group or a chat.
private val fileDownload = method("fileDownload") { strings("url is null. Aborting...") }
