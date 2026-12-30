// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.ailabels

import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree

/** The open video's title, over a row of details: its channel, badges, views and age. */
internal object TitleBlock {
    const val TREE = "video_metadata"

    private val ELEMENT = listOf(1, 168777401, 5, 377581260, 6, 1019)
    private val TRACKING = ELEMENT + 6
    private val DETAILS = ELEMENT + listOf(17, 1017)

    private const val DETAILS_BADGE = 37
    private const val BADGE = 1147
    private const val TEXT = 1
    private const val STYLE = 3
    private const val PLAIN = 42L
    private const val ICON = 7
    private const val CONTEXT = 997
    private const val ACCESSIBILITY = 2
    private const val LABEL = 1

    fun tracking(tree: ByteArray): ByteArray? = ProtoTree.bytesAt(tree, TRACKING)

    fun isBadge(path: CharSequence): Boolean = path.startsWith("$TREE.e") && "|badge.e" in path

    /** Adds a badge after YouTube's own, such as the one of videos made with AI. */
    fun withBadge(tree: ByteArray, icon: String, text: String): ByteArray {
        val badge = Proto.Writer().message(DETAILS_BADGE) {
            message(BADGE) {
                string(TEXT, text)
                number(STYLE, PLAIN)
                string(ICON, icon)
                message(CONTEXT) { message(ACCESSIBILITY) { string(LABEL, text) } }
            }
        }
        return ProtoTree.rewriteAt(tree, DETAILS) { it + badge.toByteArray() }
    }
}
