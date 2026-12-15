// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.BytecodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.descriptor
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.methods
import app.reseam.patch.points
import app.reseam.patch.proto
import app.reseam.patch.redirectTo
import app.reseam.patch.types.MethodRef

private const val OBJECT = "Ljava/lang/Object;"

/** Platform classes apps build their contexts on, besides the activities and services the suffix rules below cover. */
private val CONTEXTS = setOf(
    "Landroid/content/Context;",
    "Landroid/content/ContextWrapper;",
    "Landroid/content/MutableContextWrapper;",
    "Landroid/view/ContextThemeWrapper;",
    "Landroid/app/Application;",
    "Landroid/app/backup/BackupAgent;",
    "Landroid/app/backup/BackupAgentHelper;",
)

/** Whether a platform class is a context: every platform activity and service is one. */
internal fun isContext(platformClass: String) =
    platformClass in CONTEXTS || isActivity(platformClass) ||
        platformClass.startsWith("Landroid/") && platformClass.endsWith("Service;")

internal fun isActivity(platformClass: String) =
    platformClass.startsWith("Landroid/") && platformClass.endsWith("Activity;")

/** The framework's deprecated fragments, which ask for permissions through their activity. */
internal fun isFragment(platformClass: String) =
    (platformClass.startsWith("Landroid/app/") || platformClass.startsWith("Landroid/preference/")) &&
        platformClass.endsWith("Fragment;")

/**
 * Redirects calls to the instance methods of [owner], each named as its pair's first value, to the extension method
 * that takes the object first. Overloads of one name pair with different extension methods.
 */
internal fun BytecodeScope.redirectOn(owner: String, vararg methods: Pair<String, ExtMethod>): Int =
    methods.sumOf { (name, to) ->
        val parameters = to.ref.parameterTypes.drop(1).toTypedArray()
        redirectCalls(MethodRef(descriptor(owner), name, proto(to.ref.returnType, *parameters)), to)
    }

/**
 * Redirects calls to [name] made on a platform class or on an app class built on one, when [accepts] takes that
 * platform class. Minified apps call such methods on the platform class, but an unminified app calls them on its
 * own activity or context, which an exact redirect misses.
 */
internal fun BytecodeScope.redirectInherited(name: String, to: ExtMethod, accepts: (String) -> Boolean): Int {
    val parameters = to.ref.parameterTypes.drop(1).toTypedArray()
    val returnType = to.ref.returnType

    // points {} because redirectCalls matches the call's owner exactly, and the owner here is any app class built
    // on an accepted platform class. ownerAssignableTo cannot tell those apart (platform classes are unreadable).
    val calls = methods("callers of $name") {
        calls {
            name(name)
            params(*parameters)
            returns(returnType)
        }
    }.points("$name calls") {
        invoke(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE) {
            name(name)
            params(*parameters)
            returns(returnType)
        }
        where { methodRef?.definingClass?.let { accepts(platformAncestor(it)) } == true }
    }.all

    calls.forEach { it.redirectTo(to) }
    return calls.size
}

/** The platform class at the top of an app class's superclasses, or the class itself when the platform has it. */
private fun BytecodeScope.platformAncestor(type: String): String {
    val appClass = findClass(type) ?: return type
    return (appClass.superclassChain.lastOrNull() ?: appClass).superclass ?: OBJECT
}
