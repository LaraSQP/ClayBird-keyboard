package com.sqp.claybird.engine

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SuggestionsTest {
    @Test fun prefixIsTheLettersAndApostrophesBeforeTheCursor() {
        assertEquals("th", Suggestions.prefixBefore("hello th"))
        assertEquals("don'", Suggestions.prefixBefore("I don'"))
        assertEquals("th", Suggestions.prefixBefore("'th"))
        assertEquals("", Suggestions.prefixBefore("hello "))
        assertEquals("", Suggestions.prefixBefore("3rd"))
        assertEquals("", Suggestions.prefixBefore(""))
        assertEquals("Th", Suggestions.prefixBefore("Th"))
    }

    private val words = listOf("the", "to", "this", "that", "monday", "i'm", "don't", "they", "them", "then", "there", "these")
    private val completer = Completer(
        WordIndex.load(WordIndex.build(words)),
        Suggestions.parseCapitalize("monday Monday\ni'm I'm\n"),
    )

    @Test fun nothingBeforeTwoCharacters() {
        assertEquals(emptyList(), completer.suggest(""))
        assertEquals(emptyList(), completer.suggest("t"))
        assertEquals(emptyList(), completer.suggest("hi t"))
    }

    @Test fun bestRankFirstAtMostFive() {
        assertEquals(listOf("the", "this", "that", "they", "them"), completer.suggest("th"))
        assertEquals(listOf("the", "they", "them", "then", "there"), completer.suggest("the"))
    }

    @Test fun matchingIgnoresCaseAndApostrophesCount() {
        assertEquals("don't", completer.suggest("DON'").first())
        assertEquals("don't", completer.suggest("don").first())
    }

    @Test fun capitalizeListChangesTheShownForm() {
        assertEquals(listOf("Monday"), completer.suggest("mo"))
        assertEquals(listOf("I'm"), completer.suggest("i'"))
    }

    @Test fun realWordListGivesSensibleCompletions() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "data/words-en.txt").exists() }
        val list = File(root, "data/words-en.txt").readLines().filter { it.isNotBlank() }
        val real = Completer(WordIndex.load(WordIndex.build(list)), Suggestions.parseCapitalize(File(root, "data/capitalize-en.txt").readText()))
        for (p in listOf("th", "wh", "don", "i'", "mo", "ja", "con", "ab")) {
            val s = real.suggest(p)
            assertTrue(s.isNotEmpty() && s.size <= 5, p)
            assertTrue(s.all { it.lowercase().startsWith(p) }, "$p -> $s")
        }
        assertEquals("the", real.suggest("th").first())
        assertEquals("money", real.suggest("mon").first())
        assertTrue("Monday" in real.suggest("monda"), "capitalize list applies")
        assertEquals("I'm", real.suggest("i'").first())
    }

    @Test fun learnedWordsComeFirstAndAreNotRepeated() {
        val c = Completer(WordIndex.load(WordIndex.build(words)), Suggestions.parseCapitalize("monday Monday"))
        c.learned = LearnedSource { p, max -> listOf("Thorin", "they").filter { it.lowercase().startsWith(p.lowercase()) }.take(max) }
        assertEquals(listOf("Thorin", "they", "the", "this", "that"), c.suggest("th"))
        c.learned = LearnedSource { _, _ -> listOf("thx", "thy", "thz") } // the bar takes at most 2 learned words
        assertEquals(listOf("thx", "thy", "the", "this", "that"), c.suggest("th"))
    }

    @Test fun learnedWordsCountTowardsAvoidingVariants() {
        val c = Completer(WordIndex.load(WordIndex.build(words)), emptyMap())
        c.learned = LearnedSource { _, _ -> listOf("zorbo", "zorba", "zorbi") }
        assertEquals(listOf("zorbo", "zorba"), c.suggest("zo"))
    }
}
