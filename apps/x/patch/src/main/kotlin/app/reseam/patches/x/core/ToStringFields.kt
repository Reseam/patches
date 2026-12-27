// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.ClassTarget
import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.invokeArgumentTypes
import app.reseam.patch.dex.invokeRegisters
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.regB
import app.reseam.patch.dex.stringValue
import app.reseam.patch.fieldTarget
import app.reseam.patch.method
import app.reseam.patch.types.FieldRef
import app.reseam.patch.types.Instruction

private const val STRING_BUILDER = "Ljava/lang/StringBuilder;"

/** The field that a data class labels [label] in its `toString`. */
internal fun ClassTarget.labelledField(label: String): FieldTarget =
    fieldTarget(label) { fieldsByLabel(method("toString")).getValue(label) }

/**
 * The fields of a data class by their labels in its [toString]. R8 builds it by reading fields into registers,
 * turning values into strings, and passing labels and values to outlined append helpers, which take them in any
 * order. Following registers from each field read and each label to those helpers, in the order each helper
 * appends its arguments, pairs every value with the label before it.
 */
internal fun PatchRuntime.fieldsByLabel(toString: MethodTarget): Map<String, FieldRef> {
    val method = toString.method
    val owner = method.classDef.descriptor
    val tokens = HashMap<Int, Any>()
    val labels = ArrayDeque<String>()
    val fields = HashMap<String, FieldRef>()
    var result: Any? = null
    for (instruction in method.instructions) {
        val opcode = instruction.opcode ?: continue
        val target = instruction.regA
        val field = instruction.fieldRef?.takeIf { it.definingClass == owner }
        // A wide value fills the register after its own too.
        if (target != null && "WIDE" in opcode.name) tokens.remove(target + 1)
        when {
            instruction.stringValue != null -> tokens[target!!] = instruction.stringValue!!
            field != null -> tokens[target!!] = field
            instruction.invokeRegisters != null -> {
                val registers = instruction.argumentRegisters()
                val arguments = (appendOrder(instruction)?.map(registers::get) ?: registers).mapNotNull(tokens::get)
                result = arguments.singleOrNull() as? FieldRef
                for (token in arguments) {
                    when (token) {
                        is String -> if (token.endsWith("=")) labels.addLast(token)
                        is FieldRef -> labels.removeFirstOrNull()?.let { fields[it.substringAfter('(').removePrefix(", ").removeSuffix("=")] = token }
                    }
                }
            }
            opcode.name.startsWith("MOVE_RESULT") && target != null -> result?.let { tokens[target] = it } ?: tokens.remove(target)
            opcode.name.startsWith("MOVE") && target != null -> tokens[instruction.regB]?.let { tokens[target] = it } ?: tokens.remove(target)
            target != null && !opcode.writesNothing() -> tokens.remove(target)
        }
    }
    return fields
}

/** The first register of each argument a call passes. */
private fun Instruction.argumentRegisters(): List<Int> {
    val registers = invokeRegisters!!
    var word = 0
    return invokeArgumentTypes!!.map { type -> registers[word].also { word += type.registerWidth } }
}

/** The arguments an outlined append helper appends, in the order it appends them; null for any other call. */
private fun PatchRuntime.appendOrder(call: Instruction): List<Int>? {
    if (call.opcode != Opcode.INVOKE_STATIC && call.opcode != Opcode.INVOKE_STATIC_RANGE) return null
    val ref = call.methodRef ?: return null
    val helper = bytecode.findClass(ref.definingClass)?.method(ref.name, ref.proto) ?: return null
    var register = helper.registersSize - helper.insSize
    val parameters = helper.parameterTypes.withIndex().associate { (index, type) -> register to index.also { register += type.registerWidth } }
    return helper.instructions
        .filter { it.methodRef?.definingClass == STRING_BUILDER }
        .mapNotNull { it.invokeRegisters?.getOrNull(1)?.let(parameters::get) }
        .takeIf { it.isNotEmpty() }
}

private val String.registerWidth get() = if (this == "J" || this == "D") 2 else 1

private fun Opcode.writesNothing() =
    name.startsWith("IPUT") || name.startsWith("SPUT") || name.startsWith("APUT") || name.startsWith("IF_") ||
        name.startsWith("RETURN") || name.startsWith("GOTO") || this == Opcode.THROW
