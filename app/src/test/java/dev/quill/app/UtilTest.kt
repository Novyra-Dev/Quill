package dev.quill.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UtilTest {
    @Test fun tagsAreCleaned() =
        assertEquals(listOf("wisdom", "life", "love"), parseTags("Wisdom, life, #Love, wisdom, "))

    @Test fun tagsSplitOnHash() = assertEquals(listOf("a", "b"), parseTags("#a #b"))

    @Test fun tagsJoinAndParseRoundTrip() = assertEquals(listOf("x", "y z"), parseTags(joinTags(listOf("x", "y z"))))

    @Test fun splitsQuoteAndAuthorWithEmDash() =
        assertEquals("Be water." to "Bruce Lee", splitAttribution("“Be water.” — Bruce Lee"))

    @Test fun splitsWithPlainDashWhenAuthorLooksLikeAName() =
        assertEquals("Know thyself" to "Socrates", splitAttribution("Know thyself - Socrates"))

    @Test fun keepsDashInsideSentence() {
        val (q, a) = splitAttribution("I think — therefore I am")
        assertEquals("I think — therefore I am", q)
        assertEquals("", a)
    }

    @Test fun plainTextHasNoAuthor() = assertEquals("Hello world" to "", splitAttribution("  \"Hello world\" "))

    @Test fun searchMatchesAnyField() {
        val q = Quote(text = "Be water", author = "Bruce Lee", source = "Interview", note = "flow", tags = "martial")
        assertTrue(matches(q, ""))
        assertTrue(matches(q, "bruce"))
        assertTrue(matches(q, "FLOW"))
        assertTrue(matches(q, "martial"))
        assertFalse(matches(q, "plato"))
    }

    @Test fun attributionSkipsBlankParts() {
        assertEquals("A · B", attribution(Quote(text = "t", author = "A", source = "B")))
        assertEquals("B", attribution(Quote(text = "t", source = "B")))
        assertEquals("", attribution(Quote(text = "t")))
    }

    @Test fun shareTextFormat() {
        assertEquals("“Hi”\n— A", shareText(Quote(text = "Hi", author = "A")))
        assertEquals("“Hi”", shareText(Quote(text = "Hi")))
    }

    @Test fun backupKeyIgnoresCaseAndSpaces() =
        assertEquals(Backup.key(Quote(text = " Hi ", author = "A")), Backup.key(Quote(text = "hi", author = " a")))

    private fun q(id: Long, author: String = "", fav: Boolean = false) =
        Quote(id = id, text = "t$id", author = author, favorite = fav, createdAt = id)

    @Test fun sortNewestAndOldest() {
        val l = listOf(q(1), q(3), q(2))
        assertEquals(listOf(3L, 2L, 1L), sortQuotes(l, SortMode.NEWEST).map { it.id })
        assertEquals(listOf(1L, 2L, 3L), sortQuotes(l, SortMode.OLDEST).map { it.id })
    }

    @Test fun sortByAuthorPutsBlankLast() {
        val l = listOf(q(1, author = "Zed"), q(2), q(3, author = "adam"))
        assertEquals(listOf(3L, 1L, 2L), sortQuotes(l, SortMode.AUTHOR).map { it.id })
    }

    @Test fun sortFavoritesFirst() {
        val l = listOf(q(1), q(2, fav = true), q(3))
        assertEquals(listOf(2L, 3L, 1L), sortQuotes(l, SortMode.FAVORITES).map { it.id })
    }

    @Test fun quoteOfTheDayIsStableAndCycles() {
        val l = listOf(q(2), q(1), q(3))
        assertNull(quoteOfTheDay(emptyList(), 5))
        assertEquals(1L, quoteOfTheDay(l, 0)!!.id)
        assertEquals(2L, quoteOfTheDay(l, 1)!!.id)
        assertEquals(1L, quoteOfTheDay(l, 3)!!.id)
    }

    @Test fun authorSuggestionsRankByCount() {
        val l = listOf(q(1, author = "Plato"), q(2, author = "Plato"), q(3, author = "Seneca"), q(4))
        assertEquals(listOf("Plato", "Seneca"), authorSuggestions(l, ""))
        assertEquals(listOf("Seneca"), authorSuggestions(l, "sen"))
        assertEquals(emptyList<String>(), authorSuggestions(l, "plato"))
    }

    @Test fun markdownContainsQuoteAuthorAndTags() {
        val md = toMarkdown(listOf(Quote(text = "Hi\nthere", author = "A", tags = "x, y")))
        assertTrue(md.contains("> Hi"))
        assertTrue(md.contains("> there"))
        assertTrue(md.contains("> — A"))
        assertTrue(md.contains("#x #y"))
    }
}
