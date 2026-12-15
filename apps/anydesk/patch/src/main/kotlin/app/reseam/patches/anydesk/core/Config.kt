// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.core

import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.point

fun configKey(name: String) = klass("configKey") { enumConstants(name) }.enumConstant(name)

fun MethodTarget.configValue(key: FieldTarget, type: String) = point {
    invokeStatic { owner("com.anydesk.jni.JniAdExt"); returns(type) }
    argument(0) { field { owner(key.owner); name(key.name) } }
}
    .next { resultOf(type) }
