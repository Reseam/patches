// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

import android.media.AudioManager
import android.view.KeyEvent

fun AudioManager.pressMediaKey(key: Int) =
    listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { dispatchMediaKeyEvent(KeyEvent(it, key)) }
