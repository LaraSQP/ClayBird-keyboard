package com.sqp.claybird.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LearnedWordsTest {
    private val none: (String) -> Boolean = { false }

    @Test fun learnedOnlyFromTheSecondTyping() {
        val l = LearnedWords()
        assertTrue(l.learn("Zorbo", 1, none))
        assertEquals(emptyList(), l.suggest("zo", 2))
        assertEquals(emptyList(), l.listed())
        l.learn("zorbo", 2, none)
        assertEquals(listOf("zorbo"), l.suggest("ZO", 2)) // the form typed last
        assertEquals(listOf("zorbo"), l.listed())
    }

    @Test fun ignoresKnownShortOddAndAllCapsOnlyForm() {
        val l = LearnedWords()
        assertFalse(l.learn("the", 1) { it == "the" })
        assertFalse(l.learn("ab", 1, none))
        assertFalse(l.learn("abc1", 1, none))
        assertFalse(l.learn("'abc", 1, none))
        assertFalse(l.learn("x".repeat(31), 1, none))
        assertEquals(0, l.size)
        l.learn("Marlowe", 1, none); l.learn("Marlowe", 2, none); l.learn("MARLOWE", 3, none)
        assertEquals(listOf("Marlowe"), l.suggest("mar", 3))
    }

    @Test fun rankedByUseThenRecency() {
        val l = LearnedWords()
        for (d in 1..3) l.learn("alpha", d, none)
        for (d in 1..2) l.learn("alfie", d, none)
        for (d in 1..2) l.learn("alamo", d + 5, none)
        assertEquals(listOf("alpha", "alamo", "alfie"), l.suggest("al", 5))
        assertEquals(listOf("alpha", "alamo"), l.suggest("al", 2))
    }

    @Test fun capDropsLeastUsedThenOldest() {
        val l = LearnedWords()
        for (i in 0 until LearnedWords.CAP) l.learn("w" + i.toString().padStart(5, 'a').replace(Regex("[0-9]")) { ('a' + it.value.toInt()).toString() }, 1, none)
        assertEquals(LearnedWords.CAP, l.size)
        l.learn("keeper", 1, none); l.learn("keeper", 2, none)
        l.learn("newcomer", 3, none)
        assertEquals(LearnedWords.CAP, l.size)
        assertEquals(listOf("keeper"), l.suggest("kee", 1)) // the twice-typed word survives
    }

    @Test fun removeAndClear() {
        val l = LearnedWords()
        repeat(2) { l.learn("Zorbo", it, none); l.learn("quibble", it, none) }
        assertTrue(l.remove("ZORBO"))
        assertFalse(l.remove("zorbo"))
        assertEquals(listOf("quibble"), l.listed())
        l.clear()
        assertEquals(0, l.size)
    }

    @Test fun fileRoundTripAndBadLines() {
        val l = LearnedWords()
        repeat(3) { l.learn("Zorbo", 10 + it, none) }
        repeat(2) { l.learn("don'tcha", 5, none) }
        l.learn("once", 1, none)
        val text = l.toText()
        val back = LearnedWords.fromText(text + "garbage\nab 1 1\nword x 1\nfine 1\n\n")
        assertEquals(l.toText(), back.toText())
        assertEquals(listOf("don'tcha", "Zorbo"), back.listed())
        assertEquals(0, back.unsavedChanges)
    }

    @Test fun unsavedChangesCounting() {
        val l = LearnedWords()
        assertEquals(0, l.unsavedChanges)
        l.learn("zorbo", 1, none); l.learn("zorbo", 1, none)
        assertEquals(2, l.unsavedChanges)
        l.markSaved()
        assertEquals(0, l.unsavedChanges)
        assertFalse(l.learn("ab", 1, none))
        assertEquals(0, l.unsavedChanges)
    }

    @Test fun lookupIsFastAtTheCap() {
        val l = LearnedWords()
        val letters = "abcdefghijklmnopqrstuvwxyz"
        for (i in 0 until LearnedWords.CAP) {
            val w = "" + letters[i % 26] + letters[(i / 26) % 26] + letters[(i / 676) % 26] + "xyz"
            repeat(2) { l.learn(w, 1, none) }
        }
        repeat(200) { l.suggest("ab", 2) }
        val nanos = kotlin.system.measureNanoTime { repeat(1000) { l.suggest("ab", 2) } } / 1000
        println("learned-word lookup with ${l.size} words: ${nanos / 1000} microseconds")
        assertTrue(nanos < 5_000_000, "took $nanos ns")
    }
}
