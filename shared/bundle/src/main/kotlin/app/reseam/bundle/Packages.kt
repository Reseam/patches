// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.content.pm.PackageManager
import android.os.Process

/** Whether [packageName] is this app, which a patch can have renamed. */
fun PackageManager.isThisApp(packageName: String): Boolean = packageName in getPackagesForUid(Process.myUid()).orEmpty()
