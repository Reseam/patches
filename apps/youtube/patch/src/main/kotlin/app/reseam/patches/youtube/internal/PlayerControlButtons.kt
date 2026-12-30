// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchRuntime
import app.reseam.patch.PointTarget
import app.reseam.patch.ResourceScope
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.XmlDocument
import app.reseam.patch.XmlElement
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.resourceRef
import app.reseam.youtube.controls.bindings.PlayerControls

/** The white of icons on the player that have none of their own. The theme can give it another color. */
internal const val BUTTON_COLOR = "reseam_player_button"

internal fun PatchRuntime.addButtonColor() = resources.addColor(BUTTON_COLOR, "#FFFFFFFF")

private const val AUTO_NS = "http://schemas.android.com/apk/res-auto"
// Older releases inflate the support library's ConstraintLayout.
private val CONSTRAINT_LAYOUTS = listOf(
    "androidx.constraintlayout.widget.ConstraintLayout",
    "android.support.constraint.ConstraintLayout",
)

private const val BUTTON_VIEW = "com.google.android.libraries.youtube.common.ui.TouchImageView"
internal const val BOTTOM_CONTROLS_STUB = "video_exploder_bottom_ui_container_stub"

internal fun ResourceScope.id(name: String): Long = id("id", name)?.toLong()
    ?: error("id/$name is missing")

private fun bundledResource(path: String): ByteArray =
    PlayerControls::class.java.getResourceAsStream(path)?.use { it.readBytes() } ?: error("$path is missing")

private class BottomLayout(val thinResourcePath: String, val boldResourcePath: String, val idName: String, val position: Int)
private class TopControl(val resourcePath: String, val idName: String, val initializer: ExtMethod)
private class ButtonIcon(val name: String, val thinResourcePath: String, val boldResourcePath: String)

private val bottomLayouts = RunList<BottomLayout>()
private val bottomInitializers = RunList<ExtMethod>()
private val topControls = RunList<TopControl>()
private val buttonIcons = RunList<ButtonIcon>()

/** Adds drawable [name], which a [PlayerControls] button shows in the style of the player's own buttons. */
fun registerPlayerControlIcon(name: String, thinResourcePath: String, boldResourcePath: String) {
    buttonIcons.add(ButtonIcon(name, thinResourcePath, boldResourcePath))
}

/**
 * Registers an XML fragment for each style of player buttons, before the shared seam grafts all controls.
 * [position] orders the buttons outward from the fullscreen button, lowest nearest.
 */
fun registerPlayerControlLayout(thinResourcePath: String, boldResourcePath: String, idName: String, position: Int) {
    bottomLayouts.add(BottomLayout(thinResourcePath, boldResourcePath, idName, position))
}

/** Registers the extension initializer corresponding to a previously registered XML fragment. */
fun registerPlayerControlInitializer(initializer: ExtMethod) {
    bottomInitializers.add(initializer)
}

/** Registers a button for the row at the top of the player, before the autoplay switch. */
fun registerTopPlayerControl(resourcePath: String, idName: String, initializer: ExtMethod) {
    topControls.add(TopControl(resourcePath, idName, initializer))
}

internal fun bottomControlsInflate(bottomStub: Long) = method("bottom player controls inflate") {
    params()
    returns(Type.Object)
    literals(bottomStub)
    calls { params(); returns(Type.View) }
}

/** Where the row with the time and the fullscreen button is inflated, captured as `bottomControls`. */
internal fun ResourceScope.bottomControls(): PointTarget =
    bottomControlsInflate(id(BOTTOM_CONTROLS_STUB))
        .point("bottom controls inflate result") {
            invoke { params(); returns(Type.View) }
        }
        .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
        .captureAs("bottomControls", Type.View)

/** Adds the registered buttons and their icons to both of YouTube's bottom control layouts. */
internal fun PatchRuntime.addPlayerControlButtons() {
    val initializers = bottomInitializers.values
    val layouts = bottomLayouts.values.sortedBy { it.position }
    if (initializers.isNotEmpty()) {
        resources.bottomControls().after {
            initializers.forEach { call(it, capture("bottomControls")) }
            PlayerControls.fitButtonRow(capture("bottomControls"))
        }
    }

    addButtonColor()
    val bold = boldPlayerButtons()
    buttonIcons.values.forEach { icon ->
        if (bold) {
            addDrawable("${icon.name}_thin", bundledResource(icon.thinResourcePath))
            addDrawable("${icon.name}_bold", bundledResource(icon.boldResourcePath))
            addDrawable(icon.name, styledIcon(icon.name))
        } else addDrawable(icon.name, bundledResource(icon.thinResourcePath))
    }

    topControls.values.forEach { addTopControl(it) }

    if (layouts.isEmpty()) return
    val thinButtons = layouts.map { it.idName to it.thinResourcePath }
    if (bold) {
        addDrawable("reseam_player_button_circle", bundledResource("/buttons/bold/reseam_player_button_circle.xml"))
        addDrawable("reseam_player_button_circle_thin", bundledResource("/buttons/reseam_player_button_circle_thin.xml"))
        addButtons("youtube_controls_bottom_ui_container", thinButtons, background = "@drawable/reseam_player_button_circle_thin")
        addButtons("youtube_video_exploder_controls_bottom_ui_container", layouts.map { it.idName to it.boldResourcePath })
    } else addButtons("youtube_controls_bottom_ui_container", thinButtons)
}

private fun PatchRuntime.addTopControl(control: TopControl) {
    val autoplay = resources.id("autonav_toggle")
    resources.editXml("layout", "youtube_controls_layout") {
        val next = root.children.single { resourceRef(it["android:layout_toStartOf"].orEmpty())?.toLong() == autoplay }
        XmlDocument.compile(bundledResource(control.resourcePath).toString(Charsets.UTF_8)).use { source ->
            root.insertBefore(adopt(source.root), next)
        }
        next["android:layout_toStartOf"] = "@id/${control.idName}"
    }
    playerLayoutInitializer
        .point("autoplay switch id") { literal(autoplay) }
        .next { invokeVirtual { name("findViewById"); params(Type.Int); returns(Type.View) } }
        .captureArgumentAs("controls", 0, Type.View)
        .before { call(control.initializer, capture("controls")) }
}

private fun PatchRuntime.addDrawable(name: String, content: ByteArray) =
    resources.addFile("drawable", name, "res/drawable/$name.xml", content)

private fun styledIcon(name: String) = """
    <selector xmlns:android="http://schemas.android.com/apk/res/android">
        <item android:state_activated="true" android:drawable="@drawable/${name}_bold" />
        <item android:drawable="@drawable/${name}_thin" />
    </selector>
""".trimIndent().toByteArray()

/** Adds each button's id and fragment to [bottomLayout], between the fullscreen button and what YouTube puts next to it. */
private fun PatchRuntime.addButtons(bottomLayout: String, buttons: List<Pair<String, String>>, background: String? = null) {
    val fullscreenId = resources.id("fullscreen_button")
    resources.editXml("layout", bottomLayout) {
        declareNamespace("yt", AUTO_NS)
        val parent = CONSTRAINT_LAYOUTS.flatMap { findByTag(it) }.singleOrNull()
            ?: error("$bottomLayout has no constraint parent")
        fun idOf(element: XmlElement, attr: String) = resourceRef(element[attr].orEmpty())?.toLong()
        val nextToFullscreen = parent.children.filter { idOf(it, "yt:layout_constraintRight_toLeftOf") == fullscreenId }
        val anchor = parent.children.firstOrNull { idOf(it, "android:inflatedId") == fullscreenId }
            ?: error("fullscreen_button is missing from $bottomLayout")
        var last = "@id/fullscreen_button"
        var insertBefore = anchor
        for ((idName, resourcePath) in buttons) {
            XmlDocument.compile(bundledResource(resourcePath).toString(Charsets.UTF_8)).use { source ->
                if (background != null) source.findByTag(BUTTON_VIEW).single()["android:background"] = background
                val child = adopt(source.root)
                child["yt:layout_constraintRight_toLeftOf"] = last
                insertBefore = parent.insertBefore(child, insertBefore)
                last = "@id/$idName"
            }
        }
        nextToFullscreen.forEach { it["yt:layout_constraintRight_toLeftOf"] = last }
    }
}
