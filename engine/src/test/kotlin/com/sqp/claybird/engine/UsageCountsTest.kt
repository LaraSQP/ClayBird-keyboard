package com.sqp.claybird.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UsageCountsTest {
    @Test fun countsIgnoreCaseAndSurviveTheTextFormat() {
        val u = UsageCounts()
        u.record("Hello", 10); u.record("hello", 11); u.record("world", 11)
        assertEquals(2, u.count("hello"))
        assertEquals(mapOf("hello" to 2), u.withPrefix("HE"))
        val back = UsageCounts.fromText(u.toText())
        assertEquals(2, back.count("hello"))
        assertEquals(1, back.count("world"))
        assertEquals(0, back.unsavedChanges)
    }

    @Test fun capDropsTheLeastUsed() {
        val u = UsageCounts()
        u.record("keep", 1); u.record("keep", 1)
        for (i in 0 until UsageCounts.CAP) u.record("w" + "abcdefghij".let { s -> i.toString().map { s[it - '0'] }.joinToString("") }, 1)
        assertEquals(UsageCounts.CAP, u.size)
        assertEquals(2, u.count("keep"))
    }

    @Test fun clearForgetsEverything() {
        val u = UsageCounts()
        u.record("hello", 1)
        u.clear()
        assertEquals(0, u.size)
        assertEquals(0, u.count("hello"))
    }

    private val words = listOf("the", "to", "this", "that", "they", "them", "then", "there", "these", "thought", "thorn")
    private fun completer(counts: Map<String, Int>): Completer {
        val c = Completer(WordIndex.load(WordIndex.build(words)), emptyMap())
        c.usage = object : UsageSource {
            override fun count(word: String) = counts[word] ?: 0
            override fun withPrefix(prefix: String) = counts.filterKeys { it.startsWith(prefix) }
        }
        return c
    }

    @Test fun usedWordsMoveUp() {
        // thorn is the 11th word; used 20 times it is placed as if at rank 0 and joins the first five.
        val s = completer(mapOf("thorn" to 20)).suggest("th")
        assertTrue("thorn" in s, s.toString())
        assertEquals(5, s.size)
    }

    @Test fun oneUseMovesAWordOnlyHalfwayUp() {
        // "thought" (rank 9) used once is placed as rank 4: it displaces "them" (rank 5) but not "this" (rank 2).
        val s = completer(mapOf("thought" to 1)).suggest("th")
        assertEquals(listOf("the", "this", "that", "they", "thought"), s)
    }

    @Test fun noUsageMeansNoChange() {
        assertEquals(listOf("the", "this", "that", "they", "them"), completer(emptyMap()).suggest("th"))
    }
}
