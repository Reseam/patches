// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.download

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.download.bindings.DownloadPermission
import app.reseam.tiktok.settings.DownloadSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val URL_MODEL = "com.ss.android.ugc.aweme.base.model.UrlModel"

val downloads =
    patch(TikTokPatchStrings.downloads) {
        description(TikTokPatchStrings.downloadsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Downloads,
                TikTokStrings.sectionDownloads,
                DownloadSettings.removeWatermark,
                DownloadSettings.downloadAnyPost,
            ),
        )

        execute {
            gate(DownloadSettings.removeWatermark) {
                // The downloader keeps the chosen source address in its only UrlModel field.
                watermarkedSource.before {
                    thisObject.call(cleanSource, param(0), bool(true))
                    whenNotNull(thisObject.fieldOfType(URL_MODEL)) { returnVoid() }
                }
                log.info(
                    "Downloads: ${watermarkedSource.descriptor} uses the no-watermark source from ${cleanSource.descriptor} when there is one."
                )

                imageWatermarks.all
                    .also {
                        check(it.size == 4) {
                            "Expected four image watermark steps, found ${it.size}"
                        }
                    }
                    .forEach { step ->
                        step.alwaysReturn()
                        log.info("Downloads: ${step.descriptor} adds no watermark to images.")
                    }

                downloadPermission.after { returnValue(DownloadPermission.untranscoded(result)) }
                log.info(
                    "Downloads: ${downloadPermission.descriptor} asks for the original, untranscoded file."
                )

                commentPhotoWatermark.skip()
                log.info(
                    "Downloads: ${commentPhotoSaved.descriptor} saves comment photos without the watermark."
                )
            }
            gate(DownloadSettings.downloadAnyPost) {
                downloadPermission.after { returnValue(DownloadPermission.allow(result)) }
                log.info("Downloads: ${downloadPermission.descriptor} allows downloading every post.")

                preventDownload.alwaysReturn(false)
                log.info("Downloads: ${preventDownload.descriptor} returns false.")

                listOf(downloadAddress, noWatermarkAddress).forEach { address ->
                    address.after {
                        returnValue(DownloadPermission.downloadAddress(thisObject, result))
                    }
                    log.info(
                        "Downloads: ${address.descriptor} falls back to the playback address when the author turned downloads off."
                    )
                }
            }
        }
    }
