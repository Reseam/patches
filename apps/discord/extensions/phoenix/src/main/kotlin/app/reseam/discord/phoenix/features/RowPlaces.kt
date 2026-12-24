// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

/** What a chat row shows that tells its message. */
internal data class RowLook(val files: List<String>, val attachments: Set<String>, val voiced: Boolean) {
    fun shows(message: GivenMessage) = message.media.containsAll(attachments) && message.files.all { names -> names.any(files::contains) }

    fun fits(message: GivenMessage) = message.silent && message.files.size == files.size && message.voiced == voiced &&
        (!message.pictured || attachments.isNotEmpty()) && shows(message)
}

/**
 * Tells the messages of rows that name none by their place among [GivenMessages].
 *
 * Between two known rows, or a known one and the end of the list, as many rows as messages leave each row one message.
 * With a known row or the end on one side only, all rows must fit the messages next to it, and they may not also fit
 * with one of the messages not drawn or one of the rows not a message. A row that stays ambiguous is null.
 */
internal object RowPlaces {
    /** Rows in the order they lead to the message [beside] them, or to the end of the list for none. */
    private data class Run(val looks: List<RowLook>, val beside: Long?, val down: Boolean, val version: Int) {
        fun ordered(chat: List<GivenMessage>) = if (down) chat else chat.asReversed()

        fun leads(message: GivenMessage) = beside == null || if (down) message.id < beside else message.id > beside
    }

    private var last: Pair<Run, List<Long?>>? = null

    /** The messages of [looks] between [above] and [below], or the end of the list, when they are as many. */
    fun between(above: Long, below: Long?, looks: List<RowLook>): List<Long?>? {
        val previous = GivenMessages[above] ?: return null
        val next = below?.let(GivenMessages::get)
        val end = below ?: Long.MAX_VALUE
        if (next != null && next.channel != previous.channel || above >= end) return null
        val given = GivenMessages.between(previous.channel, above, end)
        if (given.size != looks.size) return null
        val placed = given.mapIndexed { place, message ->
            message.id.takeIf { message.author == (given.getOrNull(place - 1) ?: previous).author && looks[place].shows(message) }
        }
        link(listOf(above) + placed + next?.id)
        return placed
    }

    /** The messages of [looks] right above [below], or above the end of the list for none. */
    fun above(below: Long?, looks: List<RowLook>): List<Long?> = place(Run(looks, below, down = true, GivenMessages.version))

    /** The messages of [looks] right below [above]. */
    fun below(above: Long, looks: List<RowLook>): List<Long?> =
        place(Run(looks.asReversed(), above, down = false, GivenMessages.version)).asReversed()

    // Every row of a run asks for the same places.
    private fun place(run: Run): List<Long?> = last?.takeIf { it.first == run }?.second ?: search(run).also { last = run to it }

    private fun search(run: Run): List<Long?> {
        val beside = run.beside?.let(GivenMessages::get)
        val chats = (if (beside == null) GivenMessages.chats() else listOf(GivenMessages.chat(beside.channel))).map(run::ordered)
        val nearest = chats.map { chat -> chat.takeWhile(run::leads).takeLast(run.looks.size) }
            .singleOrNull { run.looks.fit(it, 0) && (run.down || it.last().author == beside?.author) }
            ?: return List(run.looks.size) { null }
        val placed = proven(run, nearest, beside, chats).zip(nearest) { proven, message -> message.id.takeIf { proven } }
        link(run.ordered(placed + beside?.id))
        return placed
    }

    @JvmName("orderedIds")
    private fun Run.ordered(ids: List<Long?>) = if (down) ids else ids.asReversed()

    // Which rows of [run] show their message of [nearest]: the certain ones, and those drawn next to them or to
    // [beside] before, when more of the rows around them were there.
    private fun proven(run: Run, nearest: List<GivenMessage>, beside: GivenMessage?, chats: List<List<GivenMessage>>): List<Boolean> {
        val linked = (nearest + listOfNotNull(beside)).zipWithNext { one, other -> if (run.down) one.next == other.id else other.next == one.id }
        val proven = nearest.indices.mapTo(mutableListOf()) { isCertain(run.looks, nearest, it, chats) }
        if (beside != null) proven += true
        for (place in 1..proven.lastIndex) if (linked[place - 1] && proven[place - 1]) proven[place] = true
        for (place in proven.lastIndex - 1 downTo 0) if (linked[place] && proven[place + 1]) proven[place] = true
        return proven.take(nearest.size)
    }

    // Whether the row at [place] shows its message of [nearest] even if some messages past it were not drawn, which
    // leaves the rows up to it elsewhere, or if it and rows beside it were no messages, which moves the rows before them.
    private fun isCertain(looks: List<RowLook>, nearest: List<GivenMessage>, place: Int, chats: List<List<GivenMessage>>): Boolean {
        val leading = looks.subList(0, place + 1)
        return place > 0 && chats.sumOf { chat -> (0..chat.size - leading.size).count { leading.fit(chat, it) } } == 1 &&
            (1..place).none { size -> (place..looks.lastIndex).any { last -> looks.subList(0, size).fit(nearest, last - size + 1) } }
    }

    private fun List<RowLook>.fit(messages: List<GivenMessage>, from: Int): Boolean =
        from + size <= messages.size && indices.all { this[it].fits(messages[from + it]) && messages[from + it].author == messages[from].author }

    private fun link(messages: List<Long?>) = messages.zipWithNext().forEach { (one, next) ->
        if (one != null && next != null) GivenMessages[one]?.next = next
    }
}
