package com.sqp.claybird.engine

/**
 * Finds words that the typed letters nearly spell: the typed text is compared with the start of every word, allowing
 * up to two "slips". A slip is one of:
 *  - a letter left out (`frend` for friend, `unecesary` for unnecessary: two slips),
 *  - an extra letter (`thhe`),
 *  - a wrong letter (`seperate`, one wrong vowel),
 *  - two neighbouring letters swapped (`teh`).
 * Doubled or single letters (`occured`, `tomorow`) are a left-out or an extra letter.
 *
 * Every kind of slip costs the same, so words are ranked by fewest slips and then by how common (or used) they are.
 * Two slips are allowed only when 7 or more letters were typed, so short words are not guessed wildly. Every word of the
 * list is checked against the typed text with a small table that gives up as soon as a word cannot be close enough,
 * so a whole scan costs about a millisecond on a PC (measured by the tests on the real list).
 */
object Slips {
    /** Cost of one slip (a round number, so the caller can sort by cost and a sum of slips never looks like fewer). */
    private const val SLIP = 100
    private const val NEVER = 1_000_000

    /** From this many typed letters, two slips are allowed. */
    const val TWO_SLIPS_FROM = 7

    /** Below this many typed letters, only swapped letters and extra letters are tried: a left-out or wrong letter would find too many words. */
    private const val GENERAL_FROM = 3

    /** A word that matched: its cost (100 per slip) and its rank in the list. */
    class Match(val word: String, val cost: Int, val rank: Int)

    /** The number of slips a [Match.cost] stands for. */
    fun slips(cost: Int) = (cost + SLIP - 1) / SLIP

    /**
     * Words whose start is within the allowed slips of [typed] (any case), but is not spelled exactly as typed.
     * Unordered; the caller sorts by [Match.cost], then by popularity.
     */
    fun find(index: WordIndex, typed: String): List<Match> {
        val t = typed.lowercase()
        val n = t.length
        if (n < Suggestions.MIN_PREFIX) return emptyList()
        val maxCost = if (n >= TWO_SLIPS_FROM) 2 * SLIP else SLIP
        val general = n >= GENERAL_FROM
        val typedCodes = IntArray(n) { t[it].code }

        var prev2 = IntArray(n + 1)
        var prev = IntArray(n + 1)
        var cur = IntArray(n + 1)
        val found = ArrayList<IntArray>() // (word position, cost)
        for (w in 0 until index.size) {
            val s = index.startOf(w)
            // Row j = 0: no word letter used yet; every typed letter so far is an extra letter.
            for (i in 0..n) prev[i] = if (i == 0) 0 else prev[i - 1] + SLIP
            var best = NEVER
            var j = 1
            var before = 0 // the word letter before the current one
            var p = s
            while (true) {
                val c = index.byteAt(p)
                if (c == 0) break
                p++
                cur[0] = j * (if (general) SLIP else NEVER)
                var rowMin = cur[0]
                for (i in 1..n) {
                    val tc = typedCodes[i - 1]
                    val sub = when {
                        tc == c -> 0
                        general -> SLIP
                        else -> NEVER
                    }
                    var v = prev[i - 1] + sub
                    val missing = prev[i] + (if (general) SLIP else NEVER)
                    if (missing < v) v = missing
                    val extra = cur[i - 1] + SLIP
                    if (extra < v) v = extra
                    if (i >= 2 && j >= 2 && tc == before && typedCodes[i - 2] == c) {
                        val sw = prev2[i - 2] + SLIP
                        if (sw < v) v = sw
                    }
                    cur[i] = v
                    if (v < rowMin) rowMin = v
                }
                if (j >= Suggestions.MIN_PREFIX && cur[n] < best) best = cur[n]
                if (rowMin > maxCost) { best = if (best > maxCost) NEVER else best; break }
                before = c
                val t3 = prev2; prev2 = prev; prev = cur; cur = t3
                j++
            }
            if (best in 1..maxCost) found += intArrayOf(w, best)
        }
        return found.map { Match(index.word(it[0]), it[1], index.rankAt(it[0])) }
    }
}
