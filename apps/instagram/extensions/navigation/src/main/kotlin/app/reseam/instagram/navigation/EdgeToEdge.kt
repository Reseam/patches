// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("EdgeToEdge")

package app.reseam.instagram.navigation

import android.app.Activity
import android.os.Build
import android.view.WindowInsets
import app.reseam.runtime.Export

// Instagram draws behind the system bars only from Android 15.
@Export
fun drawsEdgeToEdge(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

/** Without a gesture line Instagram makes the bar in Reels taller than the space that Reels leave for it. */
@Export
fun paddingInReels(activity: Activity, padding: Int?): Int? =
    if (padding != null && drawsEdgeToEdge() && activity.navigationInset() == 0) 0 else padding

private fun Activity.navigationInset(): Int? =
    window.decorView.rootWindowInsets?.getInsets(WindowInsets.Type.navigationBars())?.bottom
