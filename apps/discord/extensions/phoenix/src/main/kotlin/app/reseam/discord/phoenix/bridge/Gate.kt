// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.bridge

import app.reseam.discord.phoenix.Phoenix
import app.reseam.runtime.ToggleValue

class Gate internal constructor(private val setting: ToggleValue) {
    val enabled get() = setting.value

    operator fun invoke(register: () -> Unit) = Phoenix.gated({ setting.value }, register)
}
