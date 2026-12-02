// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object MediaSettings : SettingsGroup(MessengerStrings) {
    val useGalleryApp by toggle(default = false, icon = Vector.lucide("images"))
    val useCameraApp by toggle(default = false, icon = Vector.lucide("camera"))
    val askPhotoOrVideo by toggle(default = false, icon = Vector.lucide("video"))
    val pastePhotos by toggle(default = false, icon = Vector.lucide("clipboard-paste"))
    val originalPhotos by toggle(default = false, icon = Vector.lucide("image-up"))
    val originalVideos by toggle(default = false, icon = Vector.lucide("file-video-camera"))
    val saveVoiceMessages by toggle(default = false, icon = Vector.lucide("audio-lines"))
    val disableStoryAutoAdvance by toggle(default = false, icon = Vector.lucide("skip-forward"))
    val hideStoryInShareSheet by toggle(default = false, icon = Vector.lucide("share-2"))
}
