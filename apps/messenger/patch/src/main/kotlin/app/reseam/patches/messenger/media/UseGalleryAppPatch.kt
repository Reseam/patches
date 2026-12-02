// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.media

import app.reseam.messenger.media.bindings.ComposerApps
import app.reseam.messenger.settings.MediaSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val useGalleryApp = patch(MessengerPatchStrings.useGalleryApp) {
    description(MessengerPatchStrings.useGalleryAppDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, composerApps)
    settings(messengerSettings, section(MessengerSettingsPages.Media, MessengerStrings.sectionMedia, MediaSettings.useGalleryApp))

    execute { composerEvents.before { whenTrue(ComposerApps.opensGallery(param(1))) { returnVoid() } } }
}

private const val INSERT_PREVIEW = "com.facebook.xapp.messaging.composer.attachmentpreview.events.InsertAttachmentPreviewEvent"

// Every composer event goes through one dispatcher; the gallery button sends ActivateGalleryEvent.
// Camera results become previews in the message box through the composer's event dispatcher.
private val composerEvents = method("insertPreview") { strings("SyncMessageCameraResultResolver") }.point { newInstance(INSERT_PREVIEW) }
    .next { invokeStatic { hasParam("com.facebook.xapp.messaging.composer.event.ComposerEvent"); paramCount(2) } }
    .callee("composerEvents")
