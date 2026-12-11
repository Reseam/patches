// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Process
import app.reseam.bundle.ReseamPatches
import app.reseam.gmscore.settings.GmsCoreSettings
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.runtime.Export

private const val PREFERENCES = "reseam_gmscore"
private const val CHOSEN = "sign_in_chosen"

private val CHOICES = listOf(CHOICE_PLAY_SERVICES, CHOICE_GMSCORE)

internal fun isSignInChosen(context: Context) = context.preferences().getBoolean(CHOSEN, false)

/** Asks once how the app signs in. Runs in its own task, as GmsCoreMissingActivity does. */
@Export
class SignInChoiceActivity : Activity() {
    private var restart = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReseamPatches.bundle().ui(this).dialog()
            .title(GmsCoreStrings.googleSignInChoiceTitle(applicationInfo.loadLabel(packageManager).toString()))
            .choices(
                arrayOf(GmsCoreStrings.googleSignInPlayServices, GmsCoreStrings.googleSignInGmscore),
                CHOICES.indexOf(GmsCoreSettings.googleSignIn.value),
            ) { choose(CHOICES[it]) }
            .onDismiss { finish() }
            .show()
    }

    // Settings are saved in the background, and Android finishes those writes before an activity
    // stops, so the restart waits for this one to go.
    override fun onDestroy() {
        super.onDestroy()
        if (restart) restartApp()
    }

    private fun choose(choice: String) {
        GmsCoreSettings.googleSignIn.value = choice
        preferences().edit().putBoolean(CHOSEN, true).apply()
        restart = servesGmsCore(this, choice) != usesGmsCore()
    }
}

private fun Context.preferences() = getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

// As the settings screen restarts the app: native crash reporters hook exit() and kill() in the
// app's process and can block in them.
private fun Context.restartApp() {
    val launch = checkNotNull(packageManager.getLaunchIntentForPackage(packageName)) { "The app has no launcher activity" }
    startActivity(Intent.makeRestartActivityTask(launch.component))
    ProcessBuilder("/system/bin/sh", "-c", "kill -9 ${Process.myPid()}").start().waitFor()
}
