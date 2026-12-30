// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.colors

import android.annotation.TargetApi
import android.app.Activity
import android.app.Application
import android.content.res.loader.ResourcesLoader
import android.content.res.loader.ResourcesProvider
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import java.io.FileOutputStream
import java.io.IOException

@TargetApi(Build.VERSION_CODES.R)
internal fun replaceColors(app: Application, colors: Map<Int, TableColor>) {
    val loader = loaderOf(colorTable(app.resources.getResourcePackageName(colors.keys.first()), colors))
    app.resources.addLoaders(loader)
    app.registerActivityLifecycleCallbacks(
        object : Application.ActivityLifecycleCallbacks {
            // An activity has resources of its own, and reads its theme from them while it is created.
            override fun onActivityPreCreated(activity: Activity, state: Bundle?) {
                activity.resources.addLoaders(loader)
            }

            override fun onActivityCreated(activity: Activity, state: Bundle?) {}

            override fun onActivityStarted(activity: Activity) {}

            override fun onActivityResumed(activity: Activity) {}

            override fun onActivityPaused(activity: Activity) {}

            override fun onActivityStopped(activity: Activity) {}

            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}

            override fun onActivityDestroyed(activity: Activity) {}
        }
    )
}

@TargetApi(Build.VERSION_CODES.R)
private fun loaderOf(table: ByteArray): ResourcesLoader =
    try {
        val memory = Os.memfd_create("reseam-colors", 0)
        FileOutputStream(memory).write(table)
        val provider = ParcelFileDescriptor.dup(memory).use { ResourcesProvider.loadFromTable(it, null) }
        Os.close(memory)
        ResourcesLoader().apply { addProvider(provider) }
    } catch (refused: ErrnoException) {
        throw IOException(refused)
    }
