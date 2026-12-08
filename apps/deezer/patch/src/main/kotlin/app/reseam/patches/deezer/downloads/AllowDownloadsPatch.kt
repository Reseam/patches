// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.deezer.downloads

import app.reseam.deezer.licence.bindings.Licence
import app.reseam.deezer.settings.DeezerStrings
import app.reseam.deezer.settings.DownloadSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.deezer.DeezerPatchStrings
import app.reseam.patches.deezer.core.DEEZER
import app.reseam.patches.deezer.core.deezerSettings
import app.reseam.patches.deezer.core.editLicence
import app.reseam.patches.deezer.core.licenceOptions

val allowDownloads = patch(DeezerPatchStrings.allowDownloads) {
    description(DeezerPatchStrings.allowDownloadsDescription)
    compatibleWith(DEEZER)
    dependsOn(licenceOptions)
    settings(deezerSettings, section(DeezerStrings.sectionDownloads, DownloadSettings.allowDownloads))

    execute {
        editLicence(DownloadSettings.allowDownloads, Licence.allowDownloads)
    }
}
