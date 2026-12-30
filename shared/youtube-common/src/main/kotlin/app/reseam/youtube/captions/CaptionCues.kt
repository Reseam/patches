// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.captions

import android.net.Uri
import android.util.Xml
import app.reseam.bundle.openHttp
import java.io.InputStream
import org.xmlpull.v1.XmlPullParser

/** The element of one caption in YouTube's srv3 format. */
const val CUE = "p"

private const val TIMEOUT_MILLISECONDS = 10_000

class Cue(val start: Long, val end: Long, val text: String)

/** The captions at a caption track's [url]. Blocks until they arrive. */
fun downloadCues(url: String): List<Cue> {
    val uri = Uri.parse(url)
    val srv3 = uri.buildUpon().clearQuery()
    uri.queryParameterNames.filter { it != "fmt" }.forEach { srv3.appendQueryParameter(it, uri.getQueryParameter(it)) }
    return openHttp(srv3.appendQueryParameter("fmt", "srv3").toString()) {
        connectTimeout = TIMEOUT_MILLISECONDS
        readTimeout = TIMEOUT_MILLISECONDS
        // Auto-generated captions put an empty cue between lines, for the scroll.
        inputStream.use(::cues).filter { it.text.isNotEmpty() }
    }
}

fun cues(stream: InputStream): List<Cue> {
    val parser = Xml.newPullParser().apply { setInput(stream, null) }
    return buildList {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == CUE) add(parser.readCue())
        }
    }
}

// Auto-generated captions time their words one by one.
fun XmlPullParser.readCue(): Cue {
    val start = getAttributeValue(null, "t")?.toLongOrNull() ?: 0
    val duration = getAttributeValue(null, "d")?.toLongOrNull() ?: 0
    val text = buildString { while (next() != XmlPullParser.END_TAG || name != CUE) if (eventType == XmlPullParser.TEXT) append(text) }
    return Cue(start, start + duration, text.trim())
}
