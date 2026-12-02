// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.featureswitches

import app.reseam.patch.Type
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.invokeRegisters
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.regB
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.writers
import app.reseam.patch.methods
import app.reseam.patch.types.Instruction

/** Where the catalog lands in the patched APK, for the flag list to read. */
internal const val FEATURE_SWITCH_CATALOG = "assets/reseam-patches/x-feature-switches.json"

private const val REPOSITORY = "Lcom/x/featureswitches/FeatureSwitchesRepository;"

private val getters =
    setOf(
        "getBoolean", "peekBoolean", "peekBoolean\$default", "getInt", "peekInt", "getLong", "peekLong",
        "getDouble", "peekDouble", "getFloat", "peekFloat", "getString", "peekString", "getList", "peekList",
    )

private val repositoryReaders = methods("featureSwitchReaders") { calls { owner(REPOSITORY) } }

private val moves =
    setOf(
        Opcode.MOVE, Opcode.MOVE_FROM16, Opcode.MOVE_16, Opcode.MOVE_WIDE, Opcode.MOVE_WIDE_FROM16, Opcode.MOVE_WIDE_16,
        Opcode.MOVE_OBJECT, Opcode.MOVE_OBJECT_FROM16, Opcode.MOVE_OBJECT_16,
    )

private val constants =
    setOf(
        Opcode.CONST_4, Opcode.CONST_16, Opcode.CONST, Opcode.CONST_HIGH16,
        Opcode.CONST_WIDE_16, Opcode.CONST_WIDE_32, Opcode.CONST_WIDE, Opcode.CONST_WIDE_HIGH16,
    )

private class Read(val key: String, val type: String, val default: Any?)

/**
 * Every switch the app reads with a constant key, as a JSON array of its key, type and default.
 * The default is left out unless every read passes the same constant.
 */
internal fun featureSwitchCatalog(): String =
    repositoryReaders.all
        .flatMap { target ->
            val method = target.method
            method.instructions.indices.mapNotNull { at ->
                method.instructions[at].methodRef?.takeIf { it.definingClass == REPOSITORY && it.name in getters }?.let { method.read(at) }
            }
        }
        .groupBy { it.key }
        .map { (key, reads) ->
            val default = reads.map { it.default }.distinct().singleOrNull()
            listOfNotNull("\"key\":${json(key)}", "\"type\":\"${reads.first().type}\"", default?.let { "\"default\":${json(it)}" })
                .joinToString(",", "{", "}")
        }
        .joinToString(",\n", "[\n", "\n]\n")

private fun Method.read(at: Int): Read? {
    val call = instructions[at]
    val ref = call.methodRef!!
    val arguments = call.invokeRegisters!!
    val key = source(at, arguments[1])?.stringValue ?: return null
    val returns = ref.proto.substringAfter(')')
    val passed = arguments.getOrNull(2)?.let { source(at, it) }
    val default =
        when {
            // Kotlin's default-argument bridge passes false when bit 2 of its mask is set.
            ref.name.endsWith("\$default") -> arguments.getOrNull(3)?.let { source(at, it)?.literal }?.let { mask ->
                if (mask and 2L != 0L) false else passed?.literal?.let { it != 0L }
            }
            returns == Type.String -> passed?.stringValue
            else -> passed?.literal?.let { constant(returns, it) }
        }
    return Read(key, typeName(returns), default)
}

/** The instruction that produced [register] at [at], past register copies, when only one did. */
private fun Method.source(at: Int, register: Int): Instruction? {
    val writers = writers(at, register)?.takeUnless { it.fromEntry } ?: return null
    val insn = instructions[writers.indices.singleOrNull() ?: return null]
    return when (insn.opcode) {
        in moves -> source(writers.indices.single(), insn.regB!!)
        in constants -> insn
        Opcode.CONST_STRING, Opcode.CONST_STRING_JUMBO -> insn
        else -> null
    }
}

private fun constant(type: String, literal: Long): Any =
    when (type) {
        Type.Boolean -> literal != 0L
        Type.Float -> Float.fromBits(literal.toInt())
        Type.Double -> Double.fromBits(literal)
        else -> literal
    }

private fun typeName(returns: String) =
    when (returns) {
        Type.Boolean -> "boolean"
        Type.Int -> "int"
        Type.Long -> "long"
        Type.Float -> "float"
        Type.Double -> "double"
        Type.String -> "string"
        else -> "list"
    }

private fun json(value: Any): String =
    when (value) {
        is String ->
            value.map { ch ->
                when {
                    ch == '"' || ch == '\\' -> "\\$ch"
                    ch < ' ' -> "\\u%04x".format(ch.code)
                    else -> ch.toString()
                }
            }.joinToString("", "\"", "\"")
        else -> value.toString()
    }
