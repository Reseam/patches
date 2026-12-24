// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import app.reseam.discord.settings.DiscordStrings
import app.reseam.runtime.ui.Icons
import app.reseam.runtime.ui.SliderView
import app.reseam.runtime.ui.Ui
import kotlin.math.roundToInt

private const val SWATCH_SIZE = 48
private const val HUES = 359
private const val PERCENT = 100
private val OPAQUE_CODE = Regex("#?[0-9A-Fa-f]{6}")

/**
 * Picks an opaque color by its hue, saturation and brightness or by its code. The field's button,
 * described by [reset], goes back to [default], which [onPick] and [picked] tell as null.
 */
internal class ColorPicker(private val ui: Ui, initial: Int, default: Int, reset: String, private val onPick: (Int?) -> Unit) :
    LinearLayout(ui.context) {
    var picked: Int? = initial
        private set

    // Kept apart from the color, since black and grays have no hue of their own.
    private val hsv = FloatArray(3)
    private val swatch = ui.colorSwatch(SWATCH_SIZE)
    private val code = ui.textField(DiscordStrings.colorCode).action(Icons.RESET, reset) {
        show(default)
        pick(null)
    }
    private val hue = slider(DiscordStrings.colorHue, HUES) { hsv[0] = it.toFloat() }
    private val saturation = slider(DiscordStrings.colorSaturation, PERCENT) { hsv[1] = it / PERCENT.toFloat() }
    private val brightness = slider(DiscordStrings.colorBrightness, PERCENT) { hsv[2] = it / PERCENT.toFloat() }
    private var showing = false

    init {
        orientation = VERTICAL
        addView(
            LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, ui.px(16f), 0, 0)
                addView(swatch, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = ui.px(16f) })
                addView(code, LayoutParams(0, WRAP_CONTENT, 1f))
            },
        )
        listOf(DiscordStrings.colorHue to hue, DiscordStrings.colorSaturation to saturation, DiscordStrings.colorBrightness to brightness).forEach { (label, slider) ->
            addView(ui.text(label, ui.type.labelMedium, ui.colors.onSurfaceVariant).apply { setPadding(0, ui.px(12f), 0, 0) })
            addView(slider, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        show(initial)
        code.field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(text: CharSequence, start: Int, before: Int, count: Int) {}

            // A code still being typed leaves the color as it was.
            override fun afterTextChanged(text: Editable) {
                val code = text.trim()
                if (showing || !OPAQUE_CODE.matches(code)) return
                val typed = parseColor("#${code.removePrefix("#")}")
                showSliders(typed)
                pick(typed)
            }
        })
    }

    private fun slider(label: String, steps: Int, move: (Int) -> Unit): SliderView = ui.slider(steps).apply {
        contentDescription = label
        setOnChangeListener { _, position, _ ->
            move(position)
            val color = Color.HSVToColor(hsv)
            showCode(color)
            pick(color)
        }
    }

    private fun pick(color: Int?) {
        picked = color
        onPick(color)
    }

    private fun show(color: Int) {
        showSliders(color)
        showCode(color)
    }

    private fun showSliders(color: Int) {
        Color.colorToHSV(color, hsv)
        hue.setPosition(hsv[0].roundToInt())
        saturation.setPosition((hsv[1] * PERCENT).roundToInt())
        brightness.setPosition((hsv[2] * PERCENT).roundToInt())
        swatch.color = color
    }

    private fun showCode(color: Int) {
        showing = true
        code.text(formatColor(color))
        showing = false
        swatch.color = color
    }
}
