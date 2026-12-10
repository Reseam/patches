// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MediaClients")

package app.reseam.youtubemusic.androidauto

import app.reseam.runtime.Export

// Each client YouTube Music knows has its own type class; any other app gets the base class.
@Export
fun isUnknown(clientType: Any): Boolean = clientType.javaClass.superclass == Any::class.java
