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
import app.reseam.tiktok.links.bindings.ExternalLinks
import app.reseam.tiktok.settings.LinkSettings
import app.reseam.tiktok.settings.TikTokStrings

val openLinksExternally =
    patch(TikTokPatchStrings.openLinksExternally) {
        description(TikTokPatchStrings.openLinksExternallyDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Downloads,
                TikTokStrings.sectionLinks,
                LinkSettings.openLinksExternally,
            ),
        )

        execute {
            gate(LinkSettings.openLinksExternally) {
                routeOpens.all
                    .also { check(it.isNotEmpty()) { "No SmartRoute.open methods" } }
                    .forEach { open ->
                        open.before {
                            whenTrue(
                                call(
                                    ExternalLinks.open,
                                    thisObject.field(routeContext),
                                    thisObject.field(routeUrl),
                                    thisObject.field(routeData),
                                )
                            ) {
                                returnVoid()
                            }
                        }
                        log.info(
                            "External links: ${open.descriptor} opens web page routes in the browser."
                        )
                    }

                thirdPartyPage.before {
                    whenTrue(
                        call(ExternalLinks.openPage, param(0), param(1).field(thirdPartyPageUrl))
                    ) {
                        returnVoid()
                    }
                }
                log.info(
                    "External links: ${thirdPartyPage.descriptor} opens third-party pages in the browser."
                )
            }
        }
    }
