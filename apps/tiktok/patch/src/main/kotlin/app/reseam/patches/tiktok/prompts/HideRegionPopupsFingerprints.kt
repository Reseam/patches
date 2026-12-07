// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.prompts

import app.reseam.patch.klass
import app.reseam.patch.method

// The popup's show method reports the trigger_geoblock_popup event.
internal val showRegionPopup =
    method("showRegionPopup") {
        inClass(klass("com.ss.android.ugc.aweme.geoblocking.extension.TTKGeoBlockingPopup"))
        strings("trigger_geoblock_popup")
    }
