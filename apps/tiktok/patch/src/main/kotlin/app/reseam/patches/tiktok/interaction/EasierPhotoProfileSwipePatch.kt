// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val PHOTO_SWIPE_CONFIG =
    "com.ss.android.ugc.aweme.experiment.PhotoModeProfileAreaSwipeModel"

val easierPhotoProfileSwipe =
    patch(TikTokPatchStrings.easierPhotoProfileSwipe) {
        description(TikTokPatchStrings.easierPhotoProfileSwipeDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionOverlay,
                InterfaceSettings.easierPhotoProfileSwipe,
            ),
        )

        execute {
            gate(InterfaceSettings.easierPhotoProfileSwipe) {
                photoSwipeConfig.after {
                    val enable = bool(true)
                    val enableFling = bool(true)
                    val enable2Ios = bool(false)
                    val scene = nullObject
                    val enableSingle = bool(true)
                    val enableOnlyLast = bool(false)
                    returnValue(
                        newInstance(
                            PHOTO_SWIPE_CONFIG,
                            "(ZZZLjava/util/List;ZZ)V",
                            enable,
                            enableFling,
                            enable2Ios,
                            scene,
                            enableSingle,
                            enableOnlyLast,
                        )
                    )
                }
                photoSwipeExcluded.alwaysReturn(false)
            }
        }
    }

private val photoSwipeConfig =
    method("photoSwipeConfig") {
        flags(AccessFlags.STATIC)
        params()
        returns(PHOTO_SWIPE_CONFIG)
    }

// Whether the page a photo post is on is outside the config's scenes.
private val photoSwipeExcluded =
    method("photoSwipeExcluded") {
        inClass(klass(photoSwipeConfig.owner))
        accesses {
            owner(PHOTO_SWIPE_CONFIG)
            name("scene")
        }
        params(Type.String)
        returns(Type.Boolean)
    }
