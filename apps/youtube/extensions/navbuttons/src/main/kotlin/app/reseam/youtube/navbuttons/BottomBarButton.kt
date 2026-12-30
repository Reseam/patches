// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.navbuttons

import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.string
import app.reseam.youtube.navigation.NavigationBar.NavigationButton

private const val PAGE = 1
private const val LABEL = 3
private const val SPOKEN_LABEL = 4
private const val ICON = 5
private const val TRACKING = 9
private const val STYLE = 12

private const val ACCESSIBILITY_DATA = 75730170
private const val SUBSCRIPTIONS_ICON = 1155L

/** The two messages YouTube sends a button in, and the fields that differ between them. */
internal enum class ButtonFormat(val message: Int, val command: Int, val targetId: Int, val thumbnail: Int, val longPress: Int) {
    LABELLED(message = 117501096, command = 2, targetId = 10, thumbnail = 15, longPress = 17),
    ICON_ONLY(message = 318370163, command = 3, targetId = 2, thumbnail = 10, longPress = 18),
}

internal class BottomBarButton(private val encoded: ByteArray) {
    private val message: Proto.Field = Proto.fields(encoded).first { it.wireType == Proto.WIRE_LENGTH }
    private val fields = Proto.fields(checkNotNull(message.bytes))
    val format = ButtonFormat.entries.firstOrNull { it.message == message.number }
    val button = NavigationButton.fromPage(fields.string(PAGE))

    fun withLongPress(command: ByteArray): BottomBarButton {
        if (format == null) return this
        val renderer = Proto.replace(checkNotNull(message.bytes), mapOf(format.longPress to command))
        return BottomBarButton(Proto.Writer().bytes(format.message, renderer).toByteArray())
    }

    fun encodeAs(target: ButtonFormat): ByteArray {
        if (format == null || format == target) return encoded
        val renderer = Proto.Writer()
        fun move(from: Int, to: Int = from) = fields.bytes(from)?.let { renderer.bytes(to, it) }
        listOf(PAGE, SPOKEN_LABEL, ICON, TRACKING).forEach { move(it) }
        move(format.command, target.command)
        move(format.targetId, target.targetId)
        move(format.thumbnail, target.thumbnail)
        move(format.longPress, target.longPress)
        when (target) {
            ButtonFormat.LABELLED -> renderer.message(LABEL) { message(1) { string(1, spokenLabel()) } }
            ButtonFormat.ICON_ONLY -> renderer.number(STYLE, 1)
        }
        return Proto.Writer().message(target.message, renderer).toByteArray()
    }

    private fun spokenLabel(): String =
        fields.bytes(SPOKEN_LABEL)?.let { Proto.bytes(it, ACCESSIBILITY_DATA) }?.let { Proto.string(it, 2) }.orEmpty()
}

internal fun subscriptionsButton(label: String): BottomBarButton {
    val page = checkNotNull(NavigationButton.SUBSCRIPTIONS.page)
    val button =
        Proto.Writer().message(ButtonFormat.LABELLED.message) {
            string(PAGE, page)
            message(ButtonFormat.LABELLED.command) { message(Endpoints.BROWSE) { string(Endpoints.BROWSE_ID, page) } }
            message(LABEL) { message(1) { string(1, label) } }
            message(SPOKEN_LABEL) { message(ACCESSIBILITY_DATA) { string(2, label) } }
            message(ICON) { number(1, SUBSCRIPTIONS_ICON) }
            string(ButtonFormat.LABELLED.targetId, "pivot-subs")
        }
    return BottomBarButton(button.toByteArray())
}
