// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.Window
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.mainThreadHandler
import app.reseam.runtime.ui.ListItem
import app.reseam.runtime.ui.Tokens
import app.reseam.youtubecast.settings.CastStrings
import java.io.Closeable

private const val SEARCH_MILLISECONDS = 10_000L
private const val MAX_WIDTH = 640f

/** The devices to cast to and, as its last row, the app's own casting. While casting, the device and its volume. */
internal class CastSheet(private val activity: Activity, private val openAppCasting: () -> Unit) {
    private val ui = ReseamPatches.bundle().ui(activity)
    private val main = mainThreadHandler()
    private val content =
        LinearLayout(ui.context).apply {
            orientation = LinearLayout.VERTICAL
            val side = px(Tokens.SPACE_LG)
            setPadding(side, px(Tokens.SPACE_XXL), side, side)
        }

    private var devices = emptyList<CastDevice>()
    private var search: Closeable? = null
    private var searching = false
    private var controls: CastControls? = null

    private val dialog =
        object : Dialog(ui.context) {
            override fun onWindowFocusChanged(hasFocus: Boolean) {
                super.onWindowFocusChanged(hasFocus)
                if (hasFocus && search == null) render()
            }
        }

    fun show() {
        val body =
            ScrollView(ui.context).apply {
                background = ui.shape(ui.colors.surfaceContainerLow, Tokens.RADIUS_XL.toFloat(), 0f)
                addView(content)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setOnApplyWindowInsetsListener { view, insets ->
                        view.setPadding(0, 0, 0, insets.getInsets(WindowInsets.Type.navigationBars()).bottom)
                        insets
                    }
                }
            }
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(body)
        dialog.setOnDismissListener { close() }
        checkNotNull(dialog.window) { "A dialog always owns a window" }.apply {
            setBackgroundDrawable(ColorDrawable(0))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(Tokens.SCRIM)
            setGravity(Gravity.BOTTOM)
            setLayout(activity.resources.displayMetrics.widthPixels.coerceAtMost(ui.px(MAX_WIDTH)), WRAP_CONTENT)
            setWindowAnimations(android.R.style.Animation_InputMethod)
        }
        Casting.onChange = ::update
        render()
        dialog.show()
    }

    private fun close() {
        Casting.onChange = null
        endSearch()
    }

    private fun update() {
        if ((Casting.device == null) == (controls == null)) controls?.update() else render()
    }

    private fun render() {
        content.removeAllViews()
        val device = Casting.device
        controls = device?.let { CastControls(ui, it, ::stop) }
        val group = ui.itemGroup()
        controls?.let { group.add(it.row) } ?: deviceRows().forEach(group::add)
        val title = ui.text(if (device == null) CastStrings.castTo else CastStrings.castCasting, ui.type.titleLarge, ui.colors.onSurface)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) title.isAccessibilityHeading = true
        add(title)
        add(group, Tokens.SPACE_LG)
        controls?.let { add(it.stop, Tokens.SPACE_LG) }
    }

    private fun add(view: View, top: Int = 0) =
        content.addView(view, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(top) })

    private fun deviceRows(): List<ListItem> {
        val allowed = LocalNetwork.isAllowed(activity)
        if (allowed && search == null) startSearch()
        val rows =
            when {
                !allowed ->
                    listOf(
                        ui.listItem(CastStrings.castAllow).supporting(CastStrings.castAllowSummary).chevron().onClick { LocalNetwork.ask(activity) }
                    )
                devices.isNotEmpty() ->
                    devices.map { device ->
                        ui.listItem(device.name).icon(if (device.hasScreen) DeviceIcons.tv else DeviceIcons.speaker).onClick { cast(device) }
                    }
                searching -> listOf(ui.listItem(CastStrings.castSearching).trailing(spinner()).announced())
                else -> listOf(ui.listItem(CastStrings.castNothingFound).supporting(CastStrings.castNothingFoundSummary).announced())
            }
        if (!appCasts) return rows
        return rows + ui.listItem(CastStrings.castAppCasting).supporting(CastStrings.castAppCastingSummary).chevron().onClick {
            dialog.dismiss()
            openAppCasting()
        }
    }

    private fun startSearch() {
        searching = true
        search = watchCastDevices(activity.applicationContext) { found ->
            devices = found
            render()
        }
        main.postDelayed({
            searching = false
            if (devices.isEmpty()) render()
        }, SEARCH_MILLISECONDS)
    }

    private fun endSearch() {
        search?.close()
        search = null
        devices = emptyList()
        main.removeCallbacksAndMessages(null)
    }

    private fun cast(device: CastDevice) {
        endSearch()
        Casting.start(device)
    }

    private fun stop() {
        dialog.dismiss()
        Casting.stop()
    }

    private fun spinner() =
        ProgressBar(ui.context, null, android.R.attr.progressBarStyleSmall).apply {
            indeterminateTintList = ColorStateList.valueOf(ui.colors.primary)
        }

    private fun ListItem.announced() = apply { accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE }

    private fun px(dp: Int) = ui.px(dp.toFloat())
}
