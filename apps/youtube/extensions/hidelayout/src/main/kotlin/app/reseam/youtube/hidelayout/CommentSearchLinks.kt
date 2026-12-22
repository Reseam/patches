// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CommentSearchLinks")

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.number
import app.reseam.youtube.core.string

private val COMMENT_TEXT = listOf(2, 3)
private const val TEXT = 1
private const val LINK_RUN = 5
private const val STYLE_RUN = 6
private const val ICON_RUN = 8
private const val RUN_START = 1
private const val RUN_LENGTH = 2
private val SEARCH = listOf(3, 169495254, 48687709)
// Follows the linked words; the icon's place is after it, still inside the link.
private const val ICON_MARK = '\u2060'

/** An entity the app is about to store, without the search links in its text when it is a comment. Only comments have text there. */
@Export
fun withoutSearchLinks(entity: ByteArray?): ByteArray? =
    if (entity == null || ProtoTree.bytesAt(entity, COMMENT_TEXT + LINK_RUN + SEARCH) == null) entity
    else ProtoTree.rewriteAt(entity, COMMENT_TEXT, ::withoutLinks)

private fun withoutLinks(content: ByteArray): ByteArray {
    val fields = Proto.fields(content)
    val text = fields.string(TEXT) ?: return content
    val links = fields.filter { it.number == LINK_RUN && it.wireType == Proto.WIRE_LENGTH }.mapNotNull { run ->
        checkNotNull(run.bytes).takeIf { ProtoTree.bytesAt(it, SEARCH) != null }?.let(::rangeOf)
    }
    val icons = links.mapNotNull { link -> text.indexOf(ICON_MARK, link.first).takeIf { it in link }?.let { it..link.last } }
    fun moved(position: Int) = position - icons.sumOf { icon -> (position - icon.first).coerceIn(0, icon.last + 1 - icon.first) }
    return Proto.rewriteLength(content) { number, value ->
        when (number) {
            TEXT -> icons.foldRight(text) { icon, rest -> rest.removeRange(icon) }.encodeToByteArray()
            LINK_RUN, STYLE_RUN, ICON_RUN -> {
                val range = rangeOf(value)
                if (range in links || links.any { number == ICON_RUN && range.first in it }) null
                else {
                    val start = moved(range.first)
                    Proto.rewriteNumber(value, RUN_START) { start.toLong() }
                        .let { run -> Proto.rewriteNumber(run, RUN_LENGTH) { (moved(range.last + 1) - start).toLong() } }
                }
            }
            else -> value
        }
    }
}

private fun rangeOf(run: ByteArray): IntRange {
    val fields = Proto.fields(run)
    val start = fields.number(RUN_START)?.toInt() ?: 0
    return start until start + (fields.number(RUN_LENGTH)?.toInt() ?: 0)
}
