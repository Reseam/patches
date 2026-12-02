// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.media

import app.reseam.messenger.media.bindings.PastePhotos
import app.reseam.messenger.settings.MediaSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val pastePhotos = patch(MessengerPatchStrings.pastePhotos) {
    description(MessengerPatchStrings.pastePhotosDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, composerApps)
    settings(messengerSettings, section(MessengerSettingsPages.Media, MessengerStrings.sectionMedia, MediaSettings.pastePhotos))

    execute { composerInput.after { returnValue(PastePhotos.wrap(result)) } }
}

private val composerInput = klass("com.facebook.primitive.textinput.TextInputView").method("onCreateInputConnection")
