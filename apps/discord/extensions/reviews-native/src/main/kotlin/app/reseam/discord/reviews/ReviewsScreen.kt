// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.reviews

import android.app.Activity
import android.text.format.DateUtils
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.showToast
import app.reseam.discord.settings.DiscordStrings
import app.reseam.runtime.ui.ListItem
import app.reseam.runtime.ui.ListScreen
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

private val network = Executors.newSingleThreadExecutor { Thread(it, "Reseam-ReviewDB").apply { isDaemon = true } }

/** Authorizes ReviewDB's Discord application for the signed-in account, and gives Discord's redirect location. */
fun interface DiscordAuthorization {
    fun authorize(): CompletableFuture<String>
}

/** The Discord user whose reviews show, and the account looking at them. */
class ReviewedUser(val id: String, val name: String, val viewer: String)

/** A user's ReviewDB reviews over the current screen, where the viewer can write, report and delete reviews. */
class ReviewsScreen(private val activity: Activity, private val user: ReviewedUser, private val authorization: DiscordAuthorization) {
    private val ui = ReseamPatches.bundle().ui(activity)
    private val tokens = ReviewDbTokens(activity)
    private val screen = ui.listScreen(DiscordStrings.reviewsOf(user.name), DiscordStrings.searchReviews)
    private val reviews = mutableListOf<Review>()
    private val notices = mutableListOf<Review>()

    fun show() {
        screen.show()
        load(0)
    }

    private fun load(offset: Int) {
        if (offset == 0) screen.clear().group(null, listOf(ui.listItem(DiscordStrings.reviewsLoading)))
        background({ ReviewDb.reviews(user.id, offset) }) { page ->
            if (offset == 0) {
                reviews.clear()
                notices.clear()
            }
            reviews += page.reviews.filterNot(Review::isNotice)
            notices += page.reviews.filter(Review::isNotice).filter { notice -> notices.none { it.comment == notice.comment } }
            showReviews(page)
        }
    }

    private fun showReviews(page: ReviewPage) {
        screen.clear().group(null, listOf(ui.listItem(DiscordStrings.writeReview).onClick { write() }))
        if (notices.isNotEmpty()) screen.group(null, notices.map { ui.listItem(it.comment) })
        if (reviews.isEmpty()) {
            screen.group(null, listOf(ui.listItem(DiscordStrings.noReviews)))
            return
        }
        screen.group(DiscordStrings.reviewCount(page.reviewCount), reviews, object : ListScreen.Rows<Review> {
            override fun text(entry: Review) = "${entry.sender.username} ${entry.comment}"

            override fun bind(entry: Review, row: ListItem) {
                row.title(entry.sender.username).supporting("${entry.comment}\n${date(entry)}").onClick { open(entry) }
            }
        })
        if (page.hasNextPage) screen.group(null, listOf(ui.listItem(DiscordStrings.moreReviews).onClick { load(reviews.size) }))
    }

    private fun date(review: Review) = DateUtils.getRelativeTimeSpanString(review.timestamp * 1000, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)

    private fun open(review: Review) {
        val dialog = ui.dialog().title(review.sender.username).message(review.comment).dismissAction(DiscordStrings.reviewClose)
        dialog.action(DiscordStrings.reportReview) { confirmReport(review) }
        if (review.sender.discordId == user.viewer) dialog.action(DiscordStrings.deleteReview) { signedIn { token -> ReviewDb.delete(review.id, token) } }
        dialog.show()
    }

    private fun confirmReport(review: Review) {
        ui.dialog().title(DiscordStrings.reportReview).message(DiscordStrings.reportReviewMessage)
            .dismissAction(DiscordStrings.reviewCancel)
            .action(DiscordStrings.reportReview) { signedIn(done = { activity.showToast(DiscordStrings.reviewReported) }) { token -> ReviewDb.report(review.id, token) } }
            .show()
    }

    private fun write() {
        val field = ui.textField(DiscordStrings.reviewHint).multiline(4)
        ui.dialog().title(DiscordStrings.writeReview).view(field)
            .dismissAction(DiscordStrings.reviewCancel)
            .action(DiscordStrings.postReview) { field.text.trim().takeIf(String::isNotEmpty)?.let { comment -> signedIn { token -> ReviewDb.add(user.id, comment, token) } } }
            .show()
    }

    // Runs [request] with the viewer's ReviewDB token, then [done]. Without a token ReviewDB accepts, it signs in
    // first with their consent.
    private fun signedIn(done: () -> Unit = { load(0) }, request: (token: String) -> Unit) {
        val token = tokens[user.viewer] ?: return signIn(done, request)
        background({ sent(token, request) }) { sent -> if (sent) done() else signIn(done, request) }
    }

    // ReviewDB answers some requests with a bad token as a server error, so a failure checks the token itself.
    private fun sent(token: String, request: (token: String) -> Unit): Boolean =
        try {
            request(token)
            true
        } catch (error: ReviewDbException) {
            if (ReviewDb.accepts(token)) throw error
            tokens.remove(user.viewer)
            false
        }

    private fun signIn(done: () -> Unit, request: (token: String) -> Unit) {
        ui.dialog().title(DiscordStrings.reviewDbSignIn).message(DiscordStrings.reviewDbSignInMessage)
            .dismissAction(DiscordStrings.reviewCancel)
            .action(DiscordStrings.reviewDbSignInAction) {
                authorization.authorize()
                    .thenApplyAsync({ location -> ReviewDb.signIn(location).also { tokens[user.viewer] = it } }, network)
                    .whenComplete { token, error ->
                        activity.runOnUiThread { if (token != null) signedIn(done, request) else failed(error) }
                    }
            }
            .show()
    }

    private fun <T> background(work: () -> T, done: (T) -> Unit) {
        CompletableFuture.supplyAsync(work, network).whenComplete { result, error ->
            activity.runOnUiThread { if (error == null) done(result) else failed(error) }
        }
    }

    private fun failed(error: Throwable) {
        val reason = (error.cause ?: error).let { (it as? ReviewDbException)?.reason?.takeIf(String::isNotEmpty) ?: it.message }
        activity.showToast(DiscordStrings.reviewDbFailed(reason.orEmpty()))
    }
}
