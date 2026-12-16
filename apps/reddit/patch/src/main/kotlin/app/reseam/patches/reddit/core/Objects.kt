// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.core

import app.reseam.patch.ClassTarget
import app.reseam.patch.FieldTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass

/** The renamed class a coroutine class, which keeps its name, belongs to. */
fun ownerOfCoroutine(name: String, coroutine: String): ClassTarget = classTarget(name) {
    val owner = klass(coroutine).classDef.instanceFields.single { it.name == "this\$0" }.fieldType
    bytecode.findClass(owner) ?: error("$owner missing")
}

/** The static field holding a Kotlin object's one instance, which R8 renames. */
fun objectInstance(name: String, owner: ClassTarget): FieldTarget =
    fieldTarget(name) { owner.classDef.staticFields.single { it.fieldType == owner.descriptor }.ref }

val unitInstance = objectInstance("unitInstance", klass("kotlin.Unit"))
