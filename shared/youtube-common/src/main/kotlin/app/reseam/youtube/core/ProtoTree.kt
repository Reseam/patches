// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

object ProtoTree {
    class Message(val bytes: ByteArray, val fields: List<Proto.Field>)

    /** [message] and every message nested in it, outermost first; values that are not messages are skipped. */
    fun messages(message: ByteArray): Sequence<Message> = sequence {
        val fields = Proto.fieldsOrNull(message) ?: return@sequence
        yield(Message(message, fields))
        fields.filter { it.wireType == Proto.WIRE_LENGTH }.forEach { yieldAll(messages(checkNotNull(it.bytes))) }
    }

    /** The first message at any depth, [message] included, that holds field [number]. */
    fun messageWith(message: ByteArray, number: Int): ByteArray? =
        messages(message).firstOrNull { found -> found.fields.any { it.number == number } }?.bytes

    /** The value at [path], following each occurrence of a repeated field until one leads on. */
    fun bytesAt(message: ByteArray, path: List<Int>): ByteArray? =
        Proto.fieldsOrNull(message)
            ?.filter { it.number == path.first() && it.wireType == Proto.WIRE_LENGTH }
            ?.firstNotNullOfOrNull { if (path.size == 1) it.bytes else bytesAt(checkNotNull(it.bytes), path.drop(1)) }

    /** Rewrites the values at [path], every occurrence of each field on it; a missing path changes nothing. */
    fun rewriteAt(message: ByteArray, path: List<Int>, rewrite: (ByteArray) -> ByteArray): ByteArray =
        if (path.isEmpty()) rewrite(message)
        else Proto.rewriteLength(message) { number, value -> if (number == path.first()) rewriteAt(value, path.drop(1), rewrite) else value }

    /**
     * Rewrites length-delimited values at any depth: a non-null [rewrite] result replaces the value; otherwise a value
     * that is a message is searched in turn.
     */
    fun rewriteDeep(message: ByteArray, rewrite: (number: Int, value: ByteArray) -> ByteArray?): ByteArray =
        Proto.rewriteLength(message) { number, value ->
            rewrite(number, value)
                ?: try {
                    rewriteDeep(value, rewrite)
                } catch (_: MalformedProtoException) {
                    value
                }
        }

    /** Replaces every length-delimited value, at any depth, that is the UTF-8 of a key of [replacements]. */
    fun replaceStrings(message: ByteArray, replacements: Map<String, String>): ByteArray {
        val encoded = replacements.map { (from, to) -> from.encodeToByteArray() to to.encodeToByteArray() }
        return rewriteDeep(message) { _, value -> encoded.firstOrNull { (from, _) -> from.contentEquals(value) }?.second }
    }
}
