// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FollowsYouIndicator")

package app.reseam.instagram.follows

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
import android.widget.TextView
import app.reseam.instagram.settings.FollowSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export
import java.util.Collections
import java.util.WeakHashMap

// Profile view model to the user it shows; the header binds from the view model's state, not the user.
private val profileUsers = Collections.synchronizedMap(WeakHashMap<Any, Any>())

@Export external fun followedBy(user: Any): Boolean?

private fun CharSequence.hasPill() = this is Spanned && getSpans(0, length, FollowsYouPill::class.java).isNotEmpty()

private fun withFollowsYou(name: CharSequence?, context: Context): CharSequence {
    val pill = SpannableString(InstagramStrings.followsYouLabel)
    pill.setSpan(FollowsYouPill(context), 0, pill.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    return if (name.isNullOrEmpty()) pill else TextUtils.concat(name, "  ", pill)
}

@Export
fun rememberProfileUser(viewModel: Any, user: Any?) {
    if (user != null) profileUsers[viewModel] = user
}

@Export
fun profileName(name: CharSequence?, viewModel: Any?, nameView: TextView): CharSequence? {
    if (!FollowSettings.followsYouIndicator.value || name?.hasPill() == true) return name
    val user = viewModel?.let(profileUsers::get) ?: return name
    return if (followedBy(user) == true) withFollowsYou(name, nameView.context) else name
}
