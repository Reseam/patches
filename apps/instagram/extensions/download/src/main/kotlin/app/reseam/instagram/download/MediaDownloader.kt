// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MediaDownloader")

package app.reseam.instagram.download

import android.content.Context
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export
import java.util.Collections
import java.util.WeakHashMap

private val reelsMenus: MutableSet<Any> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

@Export
fun isStoryDownload(option: CharSequence?): Boolean =
    option != null && InstagramStrings.downloadLabel.contentEquals(option)

@Export
fun appendStoryDownload(items: Array<out CharSequence?>?): Array<out CharSequence?> {
    val label = InstagramStrings.downloadLabel
    if (items == null) return arrayOf<CharSequence>(label)
    if (items.any(::isStoryDownload)) return items
    return (items.asList() + label).toTypedArray()
}

@Export fun downloadLabel(): String = InstagramStrings.downloadLabel

@Export fun downloadMedia(media: Any?, context: Context?) = download(media, context)

@Export fun downloadSlide(media: Any?, context: Context?, currentIndex: Int) = download(media, context, currentIndex)

@Export fun downloadStory(owner: Any?) = downloadStoryFromOwner(owner)

@Export
fun hasReelsDownload(menu: Any): Boolean = menu in reelsMenus

@Export
fun addReelsDownload(menu: Any): Boolean = reelsMenus.add(menu)
