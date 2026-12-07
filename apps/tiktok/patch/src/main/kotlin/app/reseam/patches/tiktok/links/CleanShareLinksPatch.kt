// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.links

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.links.bindings.ShareLinks
import app.reseam.tiktok.settings.LinkSettings
import app.reseam.tiktok.settings.TikTokStrings

val cleanShareLinks =
    patch(TikTokPatchStrings.cleanShareLinks) {
        description(TikTokPatchStrings.cleanShareLinksDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Downloads,
                TikTokStrings.sectionLinks,
                LinkSettings.cleanShareLinks,
            ),
        )

        execute {
            gate(LinkSettings.cleanShareLinks) {
                shareLink.before { returnValue(call(ShareLinks.plainLink, param(0))) }
                log.info(
                    "Share links: ${shareLink.descriptor} returns the link in parameter 0 without tracking parameters or shortening."
                )

                shareLinkTask.before {
                    param(SHARE_LINK_TASK_LINK).assign(call(ShareLinks.clean, param(SHARE_LINK_TASK_LINK)))
                }
                shareLinkTaskPlainCheck.captureAs("plain").after { capture("plain").assign(bool(true)) }
                log.info(
                    "Share links: ${shareLinkTask.descriptor} delivers the link in parameter $SHARE_LINK_TASK_LINK without tracking parameters or shortening."
                )

                // A cached short link from an earlier share would skip the builder.
                cachedShareLink.before {
                    returnValue(call(shareLink, param(0), param(1), param(2), param(3), param(4)))
                }
                log.info(
                    "Share links: ${cachedShareLink.descriptor} always builds a new link through ${shareLink.descriptor}."
                )
            }
        }
    }
