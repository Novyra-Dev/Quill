package dev.quill.app

/** "Wisdom, life, #Love" -> [wisdom, life, love]. Lower case, no empty tags, no duplicates. */
fun parseTags(raw: String): List<String> =
    raw.split(',', '،', '\n', '#')
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .distinct()

fun joinTags(tags: List<String>): String = tags.joinToString(", ")

/** True when [query] appears in any text field of the quote (case-insensitive). Empty query matches all. */
fun matches(q: Quote, query: String): Boolean {
    val s = query.trim().lowercase()
    if (s.isEmpty()) return true
    return listOf(q.text, q.author, q.source, q.note, q.tags).any { it.lowercase().contains(s) }
}

/** "Author · Source", skipping blank parts. */
fun attribution(q: Quote): String =
    listOf(q.author, q.source).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" · ")

private const val QUOTE_MARKS = "\"'“”‘’«»„"

fun stripQuotes(s: String): String = s.trim().trim { it in QUOTE_MARKS }.trim()

/**
 * Splits shared text like `“Be water.” — Bruce Lee` into (quote, author).
 * Only splits when the part after the dash looks like a name (short, not starting with a lower-case letter),
 * so a dash inside a sentence is left alone.
 */
fun splitAttribution(raw: String): Pair<String, String> {
    val t = raw.trim()
    var best = -1
    var len = 0
    for (sep in listOf("—", "–", " - ", "~")) {
        val i = t.lastIndexOf(sep)
        if (i > best) { best = i; len = sep.length }
    }
    if (best > 0) {
        val q = stripQuotes(t.substring(0, best))
        val a = t.substring(best + len).trim().trim('-', '—', '–', '~', ' ')
        if (q.isNotEmpty() && a.isNotEmpty() && a.length <= 60 && !a.contains('\n') && !a.first().isLowerCase()) {
            return q to a
        }
    }
    return stripQuotes(t) to ""
}

/** Text used when sharing a quote as plain text. */
fun shareText(q: Quote): String {
    val who = attribution(q)
    return if (who.isEmpty()) "“${q.text}”" else "“${q.text}”\n— $who"
}

enum class SortMode(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    AUTHOR("Author A–Z"),
    FAVORITES("Favorites first"),
}

fun sortQuotes(list: List<Quote>, mode: SortMode): List<Quote> = when (mode) {
    SortMode.NEWEST -> list.sortedWith(compareByDescending<Quote> { it.createdAt }.thenByDescending { it.id })
    SortMode.OLDEST -> list.sortedWith(compareBy<Quote> { it.createdAt }.thenBy { it.id })
    SortMode.AUTHOR -> list.sortedWith(
        compareBy<Quote> { it.author.isBlank() }.thenBy { it.author.trim().lowercase() }.thenByDescending { it.createdAt }
    )
    SortMode.FAVORITES -> list.sortedWith(
        compareByDescending<Quote> { it.favorite }.thenByDescending { it.createdAt }.thenByDescending { it.id }
    )
}

/** The same quote all day, a different one tomorrow. [epochDay] = days since 1970-01-01. */
fun quoteOfTheDay(list: List<Quote>, epochDay: Long): Quote? {
    if (list.isEmpty()) return null
    val ordered = list.sortedBy { it.id }
    return ordered[(epochDay % ordered.size).toInt()]
}

/** Authors already in the library that match what is typed, most used first. */
fun authorSuggestions(all: List<Quote>, typed: String, limit: Int = 5): List<String> {
    val t = typed.trim().lowercase()
    val counts = all.map { it.author.trim() }.filter { it.isNotEmpty() }.groupingBy { it }.eachCount()
    return counts.entries
        .filter { t.isEmpty() || (it.key.lowercase().contains(t) && it.key.lowercase() != t) }
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(limit)
        .map { it.key }
}

fun toMarkdown(list: List<Quote>): String = buildString {
    appendLine("# Quill quotes")
    appendLine()
    for (q in list) {
        q.text.trim().lines().forEach { appendLine("> $it") }
        val who = attribution(q)
        if (who.isNotEmpty()) {
            appendLine(">")
            appendLine("> — $who")
        }
        appendLine()
        if (q.note.isNotBlank()) {
            appendLine(q.note.trim())
            appendLine()
        }
        val tags = parseTags(q.tags)
        if (tags.isNotEmpty()) {
            appendLine(tags.joinToString(" ") { "#$it" })
            appendLine()
        }
        appendLine("---")
        appendLine()
    }
}
