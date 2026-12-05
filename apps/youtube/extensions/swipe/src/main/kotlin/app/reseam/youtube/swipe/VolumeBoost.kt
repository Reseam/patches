// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.swipe

import android.media.audiofx.LoudnessEnhancer
import app.reseam.bundle.Logger
import kotlin.math.log10
import kotlin.math.roundToInt

/** Raises the loudness of the audio session that played last, since stream volume stops at its maximum. */
internal object VolumeBoost {
    private var session = 0
    private var enhancer: LoudnessEnhancer? = null

    @Volatile
    var gain = 0f
        set(value) {
            field = value
            apply()
        }

    @Synchronized
    fun attach(audioSession: Int) {
        if (audioSession == session) return
        enhancer?.release()
        enhancer = null
        session = audioSession
        apply()
    }

    @Synchronized
    private fun apply() {
        if (session == 0 || (gain == 0f && enhancer == null)) return
        runCatching {
            val effect = enhancer ?: LoudnessEnhancer(session).also { enhancer = it }
            effect.setTargetGain((2000 * log10(1 + gain)).roundToInt())
            effect.enabled = gain > 0f
        }.onFailure { Logger.error(it) { "Volume boost" } }
    }
}
