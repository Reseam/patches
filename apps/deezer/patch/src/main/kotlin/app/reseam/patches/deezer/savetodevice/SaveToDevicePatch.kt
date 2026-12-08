// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.deezer.savetodevice

import app.reseam.deezer.savetodevice.bindings.DeezerSaveToDevice
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.deezer.DeezerPatchStrings
import app.reseam.patches.deezer.core.DEEZER
import app.reseam.patches.deezer.core.deezerActivity
import app.reseam.patches.deezer.core.deezerSettings
import app.reseam.patches.deezer.downloads.allowDownloads
import app.reseam.savetodevice.settings.SaveToDeviceSettings
import app.reseam.savetodevice.settings.SaveToDeviceStrings

val saveToDevice = patch(DeezerPatchStrings.saveToDevice) {
    description(DeezerPatchStrings.saveToDeviceDescription)
    compatibleWith(DEEZER)
    dependsOn(allowDownloads)
    settings(
        deezerSettings,
        section(SaveToDeviceStrings.sectionSaveToDevice, SaveToDeviceSettings.saveFolder, SaveToDeviceSettings.saveNewDownloads),
    )

    execute {
        deezerActivity.method("onResume").after { DeezerSaveToDevice.saveNewDownloads(thisObject) }
    }
}
