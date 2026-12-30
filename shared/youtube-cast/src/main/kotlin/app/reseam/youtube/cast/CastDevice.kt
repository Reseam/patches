// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import java.net.InetSocketAddress

/** Every device with a screen plays [H264]. */
internal enum class PictureCodec { H264, VP9, AV1 }

/** A device on the network that plays media. [codec] is the best one it is documented to play. */
internal class CastDevice(val name: String, val address: InetSocketAddress, val hasScreen: Boolean, val codec: PictureCodec)
