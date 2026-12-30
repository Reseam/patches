// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import android.app.Activity
import android.app.Fragment
import android.content.Context
import android.content.Intent
import java.io.InputStream
import kotlin.concurrent.thread

/**
 * Lets the user pick a file of one of [types] and has a subclass [read] it. A framework fragment gets the result without
 * the activity forwarding it.
 */
@Suppress("DEPRECATION")
abstract class FileRequest(private vararg val types: String) : Fragment() {
    /** Runs on a thread of its own. */
    protected abstract fun read(context: Context, file: InputStream)

    fun start(activity: Activity) {
        activity.fragmentManager.beginTransaction().add(this, javaClass.name).commitNow()
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, types)
        startActivityForResult(intent, REQUEST_CODE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        fragmentManager.beginTransaction().remove(this).commit()
        val file = data?.data
        if (requestCode != REQUEST_CODE || resultCode != Activity.RESULT_OK || file == null) return
        val context = activity.applicationContext
        thread { context.contentResolver.openInputStream(file)!!.use { read(context, it) } }
    }

    private companion object {
        const val REQUEST_CODE = 0x57C5
    }
}
