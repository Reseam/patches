// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.profile

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.resourceId
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.profile.bindings.OldestPosts
import app.reseam.tiktok.profile.bindings.OldestSortMenu
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val sortProfilesByOldest =
    patch(TikTokPatchStrings.sortProfilesByOldest) {
        description(TikTokPatchStrings.sortProfilesByOldestDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionProfile,
                InterfaceSettings.sortProfilesByOldest,
            ),
        )

        execute {
            val latestRow = resourceId("id", "update_date_item")
            val latestTick = resourceId("id", "update_date_tick")
            gate(InterfaceSettings.sortProfilesByOldest) {
                val layout = sortMenu.reserveLocal("layout", Type.Int)
                sortMenuInflation.captureArgumentAs("layout", 0).before {
                    local(layout).assign(capture("layout"))
                }
                sortMenu.after {
                    val menu = result.cast("android.view.ViewGroup")
                    OldestSortMenu.addEntry(menu, local(layout), int(latestRow), int(latestTick))
                }
                sortChoice.before { param(0).assign(OldestSortMenu.sortValue(param(0))) }
                profileRequest.before {
                    val page = OldestPosts.page(thisObject, param(1), param(2))
                    whenNotNull(page) { returnValue(page) }
                }
            }
        }
    }

private val sortMenu =
    method("sortMenu") {
        returns("android.view.View")
        params(
            "android.content.Context",
            "com.ss.android.ugc.profile.platform.framework.aweme.profile.widget.awemepager.AwemePagerVM",
        )
    }

private val sortMenuInflation =
    sortMenu.point {
        invokeStatic {
            params(Type.Int, "android.view.LayoutInflater", "android.view.ViewGroup")
        }
    }

private val latestChosen =
    method("latestChosen") {
        strings("upload_date")
        calls { name("setState") }
    }

private val sortChoice =
    method("sortChoice") {
        calledBy(latestChosen)
        name("<init>")
        params(Type.Int, Type.Int)
    }

private val profileRequest =
    klass("com.ss.android.ugc.aweme.services.ProfileDependentComponentImpl")
        .method("apiExecuteGetJSONObject") { hasParam(Type.Int) }
