// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.playerui

import android.util.Xml
import java.io.InputStream
import org.xmlpull.v1.XmlPullParser

/** The element of one caption in YouTube's srv3 format. */
internal const val CUE = "p"

internal class Cue(val start: Long, val end: Long, val text: String)

internal fun cues(stream: InputStream): List<Cue> {
    val parser = Xml.newPullParser().apply { setInput(stream, null) }
    return buildList {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == CUE) add(parser.readCue())
        }
    }
}

// Auto-generated captions time their words one by one.
internal fun XmlPullParser.readCue(): Cue {
    val start = getAttributeValue(null, "t")?.toLongOrNull() ?: 0
    val duration = getAttributeValue(null, "d")?.toLongOrNull() ?: 0
    val text = buildString { while (next() != XmlPullParser.END_TAG || name != CUE) if (eventType == XmlPullParser.TEXT) append(text) }
    return Cue(start, start + duration, text.trim())
}
