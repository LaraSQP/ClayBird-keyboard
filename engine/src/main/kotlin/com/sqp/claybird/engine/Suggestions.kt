package com.sqp.claybird.engine

/** The word being typed, and the completions for it. */
object Suggestions {
    /** Lookup starts at this many typed characters. */
    const val MIN_PREFIX = 2

    /** At most this many suggestions are looked up; the bar shows as many as fit. */
    const val MAX = 5

    /**
     * The letters and apostrophes typed just before the cursor, since the last space or other character.
     * Empty when the word is stuck to a digit (`3rd`). Leading apostrophes (quotes) are not part of it.
     */
    fun prefixBefore(before: CharSequence): String {
        var i = before.length
        while (i > 0 && (before[i - 1].isLetter() || before[i - 1] == '\'')) i--
        if (i > 0 && before[i - 1].isDigit()) return ""
        while (i < before.length && before[i] == '\'') i++
        return before.substring(i)
    }

    /** Lines like `monday Monday`: the shown form of a lowercase word. */
    fun parseCapitalize(text: String): Map<String, String> =
        text.lineSequence().map { it.trim().split(' ') }.filter { it.size == 2 }.associate { it[0] to it[1] }
}

/** Where learned words come from (see [LearnedWords]); the app supplies one that is safe to use from any thread. */
fun interface LearnedSource {
    fun suggest(prefix: String, max: Int): List<String>
}

/**
 * Looks up completions and puts them in their shown form (capitalize list). The case toggle is applied by the keyboard.
 * Learned words come first (at most [LEARNED_SLOTS] of them), then the main list, where words the user has used before
 * move up (see [effectiveRank]). When fewer than [FEW] words match what was typed, words that are a slip or two away
 * from it (see [Slips]) fill the rest.
 */
class Completer(private val index: WordIndex, private val shown: Map<String, String>) {
    @Volatile var learned: LearnedSource? = null
    @Volatile var usage: UsageSource? = null

    fun suggest(before: CharSequence): List<String> {
        val prefix = Suggestions.prefixBefore(before)
        if (prefix.length < Suggestions.MIN_PREFIX) return emptyList()
        val out = ArrayList<String>()
        val seen = HashSet<String>()
        fun add(display: String): Boolean = out.size < Suggestions.MAX && seen.add(display.lowercase()) && out.add(display)
        learned?.suggest(prefix, LEARNED_SLOTS)?.take(LEARNED_SLOTS)?.forEach { add(it) }
        for (w in mainMatches(prefix)) add(shown[w] ?: w)
        if (out.size < FEW) addSlipWords(prefix, ::add)
        return out
    }

    /** Words of the main list that start with [prefix]: the most common ones plus any used ones, best first. */
    private fun mainMatches(prefix: String): List<String> {
        val u = usage
        val words = LinkedHashSet<String>(index.suggest(prefix, Suggestions.MAX))
        if (u != null) for (w in u.withPrefix(prefix).keys) if (index.rankOf(w) >= 0) words += w
        if (u == null) return words.toList()
        return words.sortedBy { effectiveRank(it, index.rankOf(it)) }.take(Suggestions.MAX)
    }

    /**
     * A word's place in the list, moved up by use: each use cuts its rank by a share, up to [MAX_USES] uses
     * (a word at rank 4,000 used 3 times is placed as if at rank 1,000; used 20 times, as if at rank 190).
     */
    private fun effectiveRank(word: String, rank: Int): Int = rank / (1 + minOf(usage?.count(word) ?: 0, MAX_USES))

    /** Adds the near-miss words: fewest slips first and, among equal slips, the most used or common word first. */
    private fun addSlipWords(prefix: String, add: (String) -> Boolean) {
        val ordered = Slips.find(index, prefix).sortedWith(compareBy({ it.cost }, { effectiveRank(it.word, it.rank) }))
        for (m in ordered) add(shown[m.word] ?: m.word)
    }

    private companion object {
        /** Below this many matches, near-miss words are tried too. */
        const val FEW = 3

        /** Room for learned words in the bar. */
        const val LEARNED_SLOTS = 2

        /** Most uses that still move a word up. */
        const val MAX_USES = 20
    }
}
