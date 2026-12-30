// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("InboxRows")

package app.reseam.tiktok.ai

import app.reseam.runtime.Export
import com.ss.android.ugc.aweme.notice.repo.list.bean.InboxEntranceCell

@Export
fun withoutTako(rows: List<InboxEntranceCell>?): List<InboxEntranceCell>? =
    rows?.filterNot(InboxEntranceCell::isTako)
