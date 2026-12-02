// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("StoryPlayback")

package app.reseam.facebook.stories

import app.reseam.facebook.settings.StorySettings
import app.reseam.runtime.Export

@Export
fun holdsFinishedCard(): Boolean = StorySettings.disableAutoAdvance.value

@Export
fun replaysFinishedCard(): Boolean = StorySettings.replayFinishedStory.value
