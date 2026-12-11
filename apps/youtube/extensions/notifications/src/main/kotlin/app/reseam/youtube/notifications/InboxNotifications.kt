// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("InboxNotifications")

package app.reseam.youtube.notifications

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.gmscore.signin.signedInToken
import app.reseam.gmscore.usesGmsCore
import app.reseam.runtime.Export
import app.reseam.youtube.settings.YouTubeStrings
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

// Replaced at patch time with the resource id of the app's own notification icon.
@Export external fun smallIcon(): Int

private const val JOB_ID = 0x5A7E1000
private const val CHANNEL = "reseam_inbox"
private const val PREFERENCES = "reseam_inbox"
private const val SEEN = "seen"
private const val SCOPE = "oauth2:https://www.googleapis.com/auth/youtube"

/**
 * Without GmsCore the app gets no pushes, so a job reads the notification inbox the way the
 * app's Notifications tab does and posts what is new.
 */
@Export
fun schedule(app: Application) {
    val jobs = app.getSystemService(JobScheduler::class.java)
    when {
        usesGmsCore() -> jobs.cancel(JOB_ID)
        jobs.getPendingJob(JOB_ID) == null -> jobs.schedule(inboxJob(app))
    }
}

private fun inboxJob(app: Application): JobInfo =
    JobInfo.Builder(JOB_ID, ComponentName(app, InboxJob::class.java))
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
        .setPeriodic(TimeUnit.MINUTES.toMillis(15))
        .setPersisted(true)
        .build()

@Export
class InboxJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread {
            val retry = try {
                postNewEntries(this)
                false
            } catch (exception: IOException) {
                Logger.warn(exception) { "Could not read the notification inbox" }
                true
            }
            jobFinished(params, retry)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = true
}

private fun postNewEntries(context: Context) {
    if (usesGmsCore()) return
    val token = signedInToken(context, SCOPE) ?: return
    val items = inbox(context, token)
    val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    val seen = preferences.getStringSet(SEEN, null)
    // The first check only learns the inbox, so turning this on does not repost old notifications.
    if (seen != null) items.filter { it.id !in seen }.forEach { post(context, it) }
    preferences.edit().putStringSet(SEEN, items.mapTo(HashSet()) { it.id }).apply()
}

private fun post(context: Context, item: InboxItem) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(CHANNEL, YouTubeStrings.inboxChannel, NotificationManager.IMPORTANCE_DEFAULT),
    )
    val open = item.link
        ?.let { Intent(Intent.ACTION_VIEW, Uri.parse(it)).setPackage(context.packageName) }
        ?: context.packageManager.getLaunchIntentForPackage(context.packageName)!!
    val notification = Notification.Builder(context, CHANNEL)
        .setSmallIcon(smallIcon())
        .setLargeIcon(item.avatar?.let(::avatar))
        .setContentTitle(item.channel)
        .setContentText(item.message)
        .setStyle(Notification.BigTextStyle().bigText(item.message))
        .setContentIntent(PendingIntent.getActivity(context, item.id.hashCode(), open, PendingIntent.FLAG_IMMUTABLE))
        .setAutoCancel(true)
        .build()
    manager.notify(item.id, JOB_ID, notification)
}

private fun avatar(url: String): Bitmap? =
    try {
        openHttp(url) { BitmapFactory.decodeStream(inputStream) }
    } catch (exception: IOException) {
        Logger.warn(exception) { "Could not load a notification avatar" }
        null
    }
