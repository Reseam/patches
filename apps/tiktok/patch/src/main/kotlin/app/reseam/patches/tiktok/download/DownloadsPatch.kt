// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.download

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.AWEME
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.download.bindings.DownloadAddress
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
            val sourceUrl =
                cleanSource
                    .point {
                        opcode(Opcode.IPUT_OBJECT)
                        field { type(URL_MODEL) }
                    }
                    .field("sourceUrl")
            gate(DownloadSettings.removeWatermark) {
                watermarkedSource.before {
                    thisObject.call(cleanSource, param(0), bool(true))
                    whenNotNull(thisObject.field(sourceUrl)) { returnVoid() }
                }
                imageWatermarks.all
                    .also {
                        check(it.size == 4) {
                            "Expected four image watermark steps, found ${it.size}"
                        }
                    }
                    .forEach { it.alwaysReturn() }
                downloadPermissions.forEach {
                    it.after { returnValue(DownloadPermission.untranscoded(result)) }
                }
                commentPhotoWatermark.skip()
            }
            gate(DownloadSettings.downloadAnyPost) {
                downloadPermissions.forEach {
                    it.after { returnValue(DownloadPermission.allow(result)) }
                }
                preventDownload.alwaysReturn(false)
                listOf(downloadAddress, cleanDownloadAddress).forEach {
                    it.after { returnValue(DownloadAddress.orPlayAddress(result, thisObject)) }
                }
            }
        }
    }

private val cleanSource =
    method("cleanSource") {
        strings("tag_no_water")
        params(AWEME, Type.Boolean)
        returns(Type.Void)
    }

private val watermarkedSource =
    method("watermarkedSource") {
        inClass(klass(cleanSource.owner))
        params(AWEME)
        returns(Type.Void)
    }

private val imageWatermarks =
    klass("com.ss.android.ugc.aweme.watermark.WaterMarkServiceImpl").methods("imageWatermarks") {
        returns(Type.Void)
        custom { name.startsWith("add") && name.endsWith("ToImage") }
    }

private val permissions = klass("com.ss.android.ugc.aweme.feed.model.AwemeACLShare")

// For the share sheet, and for the menu on a long press.
private val downloadPermissions =
    listOf(permissions.method("getDownloadGeneral"), permissions.method("getDownloadMaskPanel"))

private val preventDownload = klass(AWEME).method("isPreventDownload") { returns(Type.Boolean) }

private val video = klass("com.ss.android.ugc.aweme.feed.model.Video")

private val downloadAddress = video.method("getDownloadAddr")

private val cleanDownloadAddress = video.method("getDownloadNoWatermarkAddr")

private val commentPhotoWatermark =
    method("commentPhotoWatermark") { strings("[tiktok_logo]") }
        .point {
            invokeVirtual {
                owner("android.graphics.Canvas")
                name("drawBitmap")
            }
        }
