// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.ailabels

internal val WHITESPACE = Regex("\\s+")
private val WORD = Regex("\\S+")

/** An image in a post. [pageUrl] is the post's link. */
class PostImage(val domain: String, val url: String, val pageUrl: String)

/** What a [Post] is on its platform. */
enum class PostKind { Post, Comment }

/**
 * A post as an app shows it. [domain] names the platform, such as `x` or `reddit`. A platform that gives posts a
 * title keeps it out of [text] and passes it as [title].
 */
data class Post(
    val domain: String,
    val id: String,
    val text: String,
    val url: String,
    val authorId: String?,
    val authorName: String?,
    val createdAtMillis: Long?,
    val images: List<PostImage>,
    val title: String? = null,
    val kind: PostKind = PostKind.Post,
) {
    val wordCount: Int by lazy { text.trim().split(WHITESPACE).count { it.isNotEmpty() } }
}

/** The text up to the end of its word number [count]. */
fun String.firstWords(count: Int): String =
    WORD.findAll(this).elementAtOrNull(count - 1)?.let { substring(0, it.range.last + 1) } ?: this
