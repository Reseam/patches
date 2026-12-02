// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VideoLinks")

package app.reseam.messenger.media

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.findActivity
import app.reseam.bundle.postToMainThread
import app.reseam.messenger.settings.LinkSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import java.lang.ref.WeakReference
import java.net.URLEncoder
import java.util.Locale

private const val BROWSER = "com.facebook.browser.lite.BrowserLiteActivity"

private var behind = WeakReference<Activity>(null)

@Export
fun initVideoLinks(application: Application) {
    application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) {
            if (activity.javaClass.name != BROWSER) behind = WeakReference(activity)
        }

        override fun onActivityCreated(activity: Activity, state: Bundle?) {}
        override fun onActivityStarted(activity: Activity) {}
        override fun onActivityPaused(activity: Activity) {}
        override fun onActivityStopped(activity: Activity) {}
        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
        override fun onActivityDestroyed(activity: Activity) {}
    })
}

/** Plays a video link in the site's own player over the chat instead of the in-app browser. */
@Export
fun play(browser: Activity, intent: Intent?): Boolean {
    if (!LinkSettings.playVideoLinks.value) return false
    val embed = intent?.data?.let(::embedOf) ?: return false
    val chat = behind.get()?.takeUnless { it.isFinishing } ?: return false
    browser.finish()
    postToMainThread { show(chat, embed) }
    return true
}

/** Plays an Instagram link over the chat it was tapped in, instead of handing it to the Instagram app. */
@Export
fun playInApp(context: Context, link: Uri?): Boolean {
    if (!LinkSettings.playVideoLinks.value) return false
    val embed = link?.let(::embedOf) ?: return false
    val chat = context.findActivity() ?: return false
    postToMainThread { show(chat, embed) }
    return true
}

@SuppressLint("SetJavaScriptEnabled")
private fun show(activity: Activity, embed: String) {
    val player = WebView(activity).apply {
        settings.javaScriptEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        webChromeClient = WebChromeClient()
        loadUrl(embed)
    }
    val frame = FrameLayout(activity).apply {
        val width = activity.resources.displayMetrics.widthPixels
        addView(player, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, width * 9 / 16 + width / 3))
    }
    ReseamPatches.bundle().ui(activity).dialog().view(frame).dismissAction(MessengerStrings.close).onDismiss { player.destroy() }.show()
}

// The sites' embed players; each site sees the view, as it would for the link itself.
private fun embedOf(link: Uri): String? {
    val host = link.host?.lowercase(Locale.ROOT)?.removePrefix("www.")?.removePrefix("m.") ?: return null
    val path = link.pathSegments
    return when {
        host == "youtu.be" -> path.firstOrNull()?.let(::youtube)
        host.endsWith("youtube.com") && path.firstOrNull() == "watch" -> link.getQueryParameter("v")?.let(::youtube)
        host.endsWith("youtube.com") && path.firstOrNull() == "shorts" -> path.getOrNull(1)?.let(::youtube)
        host.endsWith("tiktok.com") && path.getOrNull(1) == "video" -> path.getOrNull(2)?.let { "https://www.tiktok.com/embed/v2/$it" }
        host == "instagram.com" && path.firstOrNull() in listOf("reel", "reels", "p") -> path.getOrNull(1)?.let { "https://www.instagram.com/reel/$it/embed" }
        host in listOf("facebook.com", "fb.watch") && (path.contains("videos") || path.firstOrNull() in listOf("watch", "reel") || host == "fb.watch") ->
            "https://www.facebook.com/plugins/video.php?show_text=false&href=" + URLEncoder.encode(link.toString(), "UTF-8")
        else -> null
    }
}

private fun youtube(id: String) = "https://www.youtube.com/embed/$id?autoplay=1"
