package com.sqp.claybird.engine

import java.io.File
import kotlin.system.measureNanoTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SlipsTest {
    private val words = listOf(
        "the", "they", "them", "then", "there", "friend", "to", "tea", "ten",
        "separate", "occurred", "tomorrow", "unnecessary", "necessary", "definitely", "acceptable",
    )
    private val index = WordIndex.load(WordIndex.build(words))
    private fun near(typed: String) = Slips.find(index, typed).sortedBy { it.cost }.map { it.word }
    private fun slipsOf(typed: String, word: String) = Slips.find(index, typed).first { it.word == word }.let { Slips.slips(it.cost) }

    @Test fun swappedNeighbours() {
        assertTrue("the" in near("teh"))
        assertEquals(1, slipsOf("teh", "the"))
    }

    @Test fun extraLetter() {
        assertTrue("the" in near("thhe"))
        assertEquals(1, slipsOf("thhe", "the"))
    }

    @Test fun missingLetter() {
        assertTrue("friend" in near("frend"))
        assertEquals(1, slipsOf("frend", "friend"))
    }

    @Test fun wrongVowelAndDoubledLetters() {
        assertEquals(1, slipsOf("seperate", "separate"))
        assertEquals(1, slipsOf("occured", "occurred"))
        assertEquals(1, slipsOf("tomorow", "tomorrow"))
    }

    @Test fun twoSlipsOnlyOnLongWords() {
        // unecesary: two letters left out, 9 typed letters
        assertEquals(2, slipsOf("unecesary", "unnecessary"))
        // definately: one wrong vowel; accaptable: wrong vowel
        assertEquals(1, slipsOf("definately", "definitely"))
        // 6 typed letters: only one slip is allowed, so two slips find nothing
        assertFalse("necessary" in near("nxcesx"))
        assertFalse("separate" in near("saprte"))
    }

    @Test fun exactStartsAreNotNearMisses() {
        assertFalse("friend" in near("fri"))
    }


    @Test fun twoLetterEntriesStayStrict() {
        // at 2 letters only swaps and extra letters are tried, never a missing or a wrong letter
        assertTrue(near("xq").isEmpty())
    }

    @Test fun completerFillsWithSlipsOnlyWhenFewMatch() {
        val c = Completer(index, emptyMap())
        assertEquals(listOf("the", "they", "them", "then", "there"), c.suggest("the"))
        assertEquals("friend", c.suggest("frend").first())
        assertEquals("unnecessary", c.suggest("unecesary").first())
    }

    @Test fun realWordListSpeedAndSense() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "data/words-en.txt").exists() }
        val list = File(root, "data/words-en.txt").readLines().filter { it.isNotBlank() }
        val real = Completer(WordIndex.load(WordIndex.build(list)), emptyMap())
        val cases = mapOf(
            "teh" to "the", "frend" to "friend", "seperate" to "separate", "occured" to "occurred", "tomorow" to "tomorrow",
            "unecesary" to "unnecessary", "definately" to "definitely", "acceptible" to "acceptable", "recieve" to "receive",
            "wich" to "which", "beleive" to "believe", "untill" to "until", "calender" to "calendar", "aceptable" to "acceptable",
        )
        for ((typed, want) in cases) println("$typed -> ${real.suggest(typed)}")
        for ((typed, want) in cases) assertTrue(want in real.suggest(typed).map { it.lowercase() }, "$typed -> ${real.suggest(typed)}")
        for (typed in listOf("qxzvbnmk", "unecesary", "zzzz")) {
            repeat(30) { real.suggest(typed) }
            val nanos = measureNanoTime { repeat(100) { real.suggest(typed) } } / 100
            println("slip lookup for '$typed' on the real list: ${nanos / 1000} microseconds")
            assertTrue(nanos < 100_000_000, "took $nanos ns")
        }
    }
}
