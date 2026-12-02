// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.media

import app.reseam.messenger.media.bindings.ComposerApps
import app.reseam.messenger.settings.MediaSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val useCameraApp = patch(MessengerPatchStrings.useCameraApp) {
    description(MessengerPatchStrings.useCameraAppDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, composerApps)
    settings(messengerSettings, section(MessengerSettingsPages.Media, MessengerStrings.sectionMedia, MediaSettings.useCameraApp, MediaSettings.askPhotoOrVideo))

    execute { cameraStart.before { whenTrue(ComposerApps.opensCamera()) { returnVoid() } } }
}

private val cameraStart = method("cameraStart") {
    literals(7377L)
    params("com.facebook.messaging.montage.composer.model.MontageComposerFragmentParams", "com.facebook.messaging.send.trigger.NavigationTrigger")
}
