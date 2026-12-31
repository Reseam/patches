// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.mainActivityOnCreate
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.fixStatusBarRoom
import app.reseam.youtube.misc.bindings.StatusBar
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings

val hideStatusBar = patch(YouTubePatchStrings.hideStatusBar) {
    description(YouTubePatchStrings.hideStatusBarDescription)
    compatibleWith(YOUTUBE)
    dependsOn(fixStatusBarRoom)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionGeneral, AppearanceSettings.hideStatusBar))

    execute {
        mainActivityOnCreate.after { StatusBar.hide(thisObject) }
        dialogStarted.after { StatusBar.hideInDialog(thisObject) }
        bytecode.redirectCalls("android.view.View", "setSystemUiVisibility", StatusBar.setSystemUiVisibility)
        bytecode.redirectCalls("android.view.WindowInsetsController", "show", StatusBar.show)
    }
}

// A dialog is a window of its own, and Android shows the status bar while one has focus.
private val componentDialog = klass("component dialog") {
    extends("android.app.Dialog")
    custom { methods.any { it.name == "getOnBackPressedDispatcher" } }
}

private val dialogStarted = method("dialog started") {
    inClass(componentDialog)
    name("onStart")
    params()
}
