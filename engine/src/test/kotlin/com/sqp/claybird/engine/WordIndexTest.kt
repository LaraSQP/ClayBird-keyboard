package com.sqp.claybird.engine

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WordIndexTest {
    private val small = listOf("the", "to", "and", "of", "a", "in", "is")

    @Test fun smallExampleRoundTrips() {
        val idx = WordIndex.load(WordIndex.build(small))
        assertEquals(small.size, idx.size)
        small.forEachIndexed { rank, w -> assertEquals(rank, idx.rankOf(w)) }
        assertEquals(-1, idx.rankOf("th"))
        assertEquals(listOf("the"), idx.suggest("th"))
        assertEquals(listOf("to", "the").sortedBy { small.indexOf(it) }, idx.suggest("t"))
        assertEquals(listOf("the"), idx.suggest("TH"))
    }

    @Test fun wordsAreStoredSortedByBytes() {
        val idx = WordIndex.load(WordIndex.build(listOf("zoo", "don't", "apple", "dont", "do")))
        val sorted = (0 until idx.size).map { idx.word(it) }
        assertEquals(listOf("apple", "do", "don't", "dont", "zoo"), sorted)
    }

    private fun realWords(): List<String> {
        val dir = System.getProperty("claybird.dataDir") ?: "../data"
        return File(dir, "words-en.txt").readLines()
    }

    @Test fun realListMatchesTheTextFile() {
        val words = realWords()
        val idx = WordIndex.load(WordIndex.build(words))
        assertEquals(30000, idx.size)
        words.forEachIndexed { rank, w -> assertEquals(rank, idx.rankOf(w), w) }
        val sorted = (0 until idx.size).map { idx.word(it) }
        assertEquals(sorted.sortedWith { a, b -> a.compareTo(b) }, sorted)
    }

    @Test fun suggestionsAreBestRankFirstAndFiveAtMost() {
        val words = realWords()
        val idx = WordIndex.load(WordIndex.build(words))
        for (prefix in listOf("th", "co", "con", "don'", "mo", "i'")) {
            val got = idx.suggest(prefix)
            val want = words.filter { it.startsWith(prefix) }.take(5)
            assertEquals(want, got, prefix)
        }
        assertEquals(emptyList(), idx.suggest("qqqqq"))
    }

    @Test fun lookupIsFast() {
        val idx = WordIndex.load(WordIndex.build(realWords()))
        repeat(200) { idx.suggest("co") } // warm up
        val t0 = System.nanoTime()
        repeat(1000) { idx.suggest("co"); idx.suggest("s") }
        val perCallMs = (System.nanoTime() - t0) / 2000 / 1e6
        println("suggest: $perCallMs ms per call")
        assertTrue(perCallMs < 5.0, "too slow: $perCallMs ms")
    }
}
