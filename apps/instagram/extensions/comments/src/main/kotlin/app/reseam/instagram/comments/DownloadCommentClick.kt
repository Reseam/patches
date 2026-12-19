// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.comments

import app.reseam.runtime.Export

// Stays off the bundle's relocated stdlib like CopyCommentClick. The patch emits the body.
@Export
class DownloadCommentClick(@JvmField val comment: Any?) : () -> Any? {
    @Export override external fun invoke(): Any?
}
