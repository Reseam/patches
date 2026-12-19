// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media

import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.MediaSettings
import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

// 100 makes much larger files for no visible gain once the server compresses them again.
private const val PHOTO_QUALITY = 95
private const val QUALITY_OVERRIDE_ENABLED = "dev_options_image_upload_quality_override_enabled"
private const val QUALITY_OVERRIDE = "image_upload_quality"

val bestUploadQuality = patch(InstagramPatchStrings.bestUploadQuality) {
    description(InstagramPatchStrings.bestUploadQualityDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Media, InstagramStrings.sectionMedia, MediaSettings.bestUploadQuality))

    execute {
        gate(MediaSettings.bestUploadQuality) {
            highQualityVideos.alwaysReturn(true)
            photoWriter.before {
                val quality = thisObject.field(photoQuality)
                thisObject.set(photoQuality, callStatic("java.lang.Math", "max", "(II)I", quality, int(PHOTO_QUALITY)))
            }
            // Photos encoded natively skip that writer and take their quality from Instagram's developer override.
            overridesPhotoQuality.alwaysReturn(true)
            overriddenPhotoQuality.alwaysReturn(PHOTO_QUALITY)
        }
    }
}

// Reads Instagram's own "Upload at highest quality" setting.
private val highQualityVideos = method("uploadReport") { strings("is_high_quality_upload_on"); returns(Type.Void) }
    .point { string("is_high_quality_upload_on") }
    .previous { invokeStatic { returns(Type.Boolean); paramCount(1) } }
    .callee("highQualityVideos")

private val photoWriter = method("photoWriter") {
    strings("jpeg_bitmap_compress_error")
    returns(Type.Boolean)
    paramCount(0)
}

private val photoQuality = photoWriter
    .point { field { owner("android.graphics.Bitmap\$CompressFormat"); name("JPEG") } }
    .next { opcode(Opcode.IGET) }
    .field("photoQuality")

private val developerPreferences = method("developerPreferences") { strings(QUALITY_OVERRIDE_ENABLED, QUALITY_OVERRIDE) }

private val overridesPhotoQuality = developerPreference(QUALITY_OVERRIDE_ENABLED, Type.Boolean)

private val overriddenPhotoQuality = developerPreference(QUALITY_OVERRIDE, Type.Int)

private fun developerPreference(key: String, type: String): MethodTarget {
    val preference = developerPreferences.point { string(key) }.next { opcode(Opcode.IPUT_OBJECT) }.field(key)
    return method(key) {
        inClass(klass(preference.owner))
        accesses { owner(preference.owner); name(preference.name) }
        paramCount(0)
        returns(type)
    }
}
