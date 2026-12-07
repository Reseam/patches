// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.klass
import app.reseam.patch.method

internal val liveButtonEnabled =
    klass("com.bytedance.tiktok.homepage.mainfragment.toolbar.LiveIconGenerator").method("enabled")
