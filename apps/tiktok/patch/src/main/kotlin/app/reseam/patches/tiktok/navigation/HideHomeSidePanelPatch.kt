// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.navigation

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
import app.reseam.tiktok.settings.NavigationSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideHomeSidePanel =
    patch(TikTokPatchStrings.hideHomeSidePanel) {
        description(TikTokPatchStrings.hideHomeSidePanelDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Navigation,
                TikTokStrings.sectionNavigation,
                NavigationSettings.hideHomeSidePanel,
            ),
        )

        execute {
            gate(NavigationSettings.hideHomeSidePanel) { sidePanelEnabled.alwaysReturn(false) }
        }
    }

private val sidePanelAvailable =
    method("sidePanelAvailable") {
        inClass(klass("com.ss.android.ugc.aweme.sidebar.HomeSidebarServiceImpl"))
        params()
        returns(Type.Boolean)
        calls { name("isLogin") }
    }

private val sidePanelEnabled =
    method("sidePanelEnabled") {
        flags(AccessFlags.STATIC)
        returns(Type.Boolean)
        calledBy(sidePanelAvailable)
        calls {
            owner("java.lang.Number")
            name("floatValue")
        }
    }
