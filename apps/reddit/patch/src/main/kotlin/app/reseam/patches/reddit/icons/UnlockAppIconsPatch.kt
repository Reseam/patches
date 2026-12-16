// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.icons

import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings

private const val ACTIVITY = "android.app.Activity"
private const val INTENT = "android.content.Intent"
private const val BUNDLE = "android.os.Bundle"
private const val NEW_TASK_CLEAR_TASK = 0x10008000

val unlockAppIcons = patch(RedditPatchStrings.unlockAppIcons) {
    description(RedditPatchStrings.unlockAppIconsDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionAppearance, RedditSettings.chooseAppIcon))

    execute {
        // isLocked is the last parameter.
        launcherIcon.method("<init>").before { lastParam.assign(bool(false)) }
        // Reddit only links its icon picker from the Premium screen. The settings cover this activity until it closes,
        // so the picker opens in a new one.
        onAction(RedditSettings.chooseAppIcon) {
            val picker = call(iconPickerIntent, activity, newInstance(BUNDLE))
                .callVirtual(INTENT, "setFlags", "(I)Landroid/content/Intent;", int(NEW_TASK_CLEAR_TASK))
            activity.callVirtual(ACTIVITY, "startActivity", "(Landroid/content/Intent;)V", picker)
        }
    }
}

private val launcherIcon = klass("launcherIcon") { strings("LauncherIconUiModel(id=") }

private val iconPickerIntent = klass("com.reddit.launchericons.deeplink.LauncherIconsDeepLinkModule").method("openAltAppIcons")
