// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.core

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.invoke

const val INSTAGRAM_PACKAGE = "com.instagram.android"

val INSTAGRAM: CompatiblePackage = INSTAGRAM_PACKAGE("459.1.0.56.68")

const val USER_SESSION = "com.instagram.common.session.UserSession"
const val MEDIA_OPTION = "com.instagram.feed.media.mediaoption.MediaOption\$Option"
const val FRAGMENT_ACTIVITY = "androidx.fragment.app.FragmentActivity"
const val REEL_ITEM = "com.instagram.model.reels.ReelItem"
const val EXTENDED_IMAGE_URL = "com.instagram.model.mediasize.ExtendedImageUrl"
const val IMAGE_INFO = "com.instagram.model.mediasize.ImageInfo"
const val VIDEO_VERSION_INTF = "com.instagram.api.schemas.VideoVersionIntf"
const val FRIENDSHIP_STATUS = "com.instagram.user.model.FriendshipStatus"
const val PANDO_FRIENDSHIP_STATUS = "com.instagram.user.model.ImmutablePandoFriendshipStatus"
const val REELS_CONFIG = "com.instagram.clips.intf.ClipsViewerConfig"
const val REELS_SOURCE = "com.instagram.clips.intf.ClipsViewerSource"
const val FUNCTION0 = "kotlin.jvm.functions.Function0"
const val FUNCTION1 = "kotlin.jvm.functions.Function1"
const val DRAWABLE = "android.graphics.drawable.Drawable"
const val SCALE_TYPE = "android.widget.ImageView\$ScaleType"
const val FRAGMENT = "androidx.fragment.app.Fragment"
const val INTEGER = "java.lang.Integer"
const val LONG = "java.lang.Long"
const val BOOLEAN = "java.lang.Boolean"
const val INSTAGRAM_ACTIVITY = "com.instagram.base.activity.IgFragmentActivity"
const val IMAGE_URL = "com.instagram.common.typedurl.ImageUrl"
const val SIMPLE_IMAGE_URL = "com.instagram.common.typedurl.SimpleImageUrl"
const val THREAD_KEY = "com.instagram.model.direct.DirectThreadKey"
const val SHARE_TARGET = "com.instagram.model.direct.DirectShareTarget"
const val RECIPIENT = "com.instagram.pendingmedia.model.recipients.PendingRecipient"
