// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.video

import app.reseam.bundle.Logger
import app.reseam.runtime.Export
import app.reseam.youtube.core.debug
import app.reseam.youtube.player.Event

@Export
object VideoQuality {
    @Export
    interface Menu {
        @Export fun patch_setQuality(quality: Option?)
    }

    @Export
    interface Option {
        @Export fun patch_getQualityName(): String?

        @Export fun patch_getResolution(): Int
    }

    const val AUTOMATIC = -2

    private const val DEFAULT_FRAME_RATE = 30

    /** Only names of faster qualities carry their frame rate. */
    val frameRate: Int
        get() = current?.patch_getQualityName()?.substringAfter('p')?.takeWhile(Char::isDigit)?.toIntOrNull() ?: DEFAULT_FRAME_RATE

    val onChange = Event<Option?>()

    private var menu: Menu? = null
    private var desiredResolution: () -> Int = { AUTOMATIC }
    private var needsUpdating = false

    var available: Array<out Option?>? = null
        private set

    var current: Option? = null
        private set(quality) {
            if (field === quality) return
            field = quality
            onChange.fire(quality)
        }

    internal fun reset() {
        desiredResolution = { AUTOMATIC }
        needsUpdating = false
        available = null
        menu = null
        current = null
    }

    /** Some qualities report a resolution that disagrees with their name. */
    @Export
    @JvmStatic
    fun fixResolution(name: String?, quality: Int): Int {
        if (name == null || name.startsWith(quality.toString())) return quality
        val fixed = name.substringBefore('p', "").toIntOrNull() ?: return quality
        Logger.debug { "Fixed quality resolution $quality -> $fixed" }
        return fixed
    }

    @Export
    @JvmStatic
    fun update(qualities: Array<out Option?>?, menu: Menu?, originalIndex: Int): Int = runCatching {
        select(qualities, menu, originalIndex)
    }
        .onFailure { Logger.error(it) { "Video quality update failure" } }
        .getOrDefault(originalIndex)

    private fun select(qualities: Array<out Option?>?, menu: Menu?, originalIndex: Int): Int {
        if (qualities.isNullOrEmpty()) return originalIndex
        this.menu = menu
        val changed = !available.contentEquals(qualities)
        if (changed) {
            available = qualities
            Logger.debug { "Video qualities: ${qualities.contentToString()}" }
        }
        val index = originalIndex.coerceIn(qualities.indices)
        val selected = qualities[index]
        if (selected != null && selected.patch_getResolution() != AUTOMATIC) {
            current = selected
            needsUpdating = false
            return index
        }
        if (needsUpdating) needsUpdating = false else if (!changed) return index
        val desiredResolution = desiredResolution()
        if (desiredResolution == AUTOMATIC) return index

        // The video already plays at this quality, but the menu still says Auto.
        val desired =
            qualities.indices.firstOrNull { i ->
                val resolution = qualities[i]?.patch_getResolution() ?: return@firstOrNull false
                (resolution != AUTOMATIC && resolution <= desiredResolution) ||
                    i == qualities.lastIndex
            } ?: return index
        current = qualities[desired]
        return desired
    }

    /** Read when the video's qualities arrive, by then the player shows what kind of video plays. */
    fun setDesiredResolution(resolution: () -> Int) {
        desiredResolution = resolution
        needsUpdating = true
    }

    fun change(quality: Option?) {
        val menu = menu ?: return Logger.error { "Cannot change quality: no quality menu" }
        menu.patch_setQuality(quality)
    }

    fun isPremium(quality: Option?): Boolean =
        quality?.patch_getQualityName()?.contains("Premium") == true
}
