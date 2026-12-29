package com.sqp.claybird.engine

/**
 * Words the user types that are not in the main list.
 * No Android code: the app reads and writes [toText] / [fromText] and decides when to call [learn].
 *
 * A word is counted each time it is typed. It becomes a suggestion only from its [MIN_COUNT]th time, so one typo is
 * never learned. At most [CAP] words are kept (the least used, then the oldest, are dropped first).
 * Not thread safe: use it from one thread and hand a copy of [toText] to the thread that writes the file.
 */
class LearnedWords private constructor(private val entries: LinkedHashMap<String, Entry>) {
    class Entry(var form: String, var count: Int, var lastUsedDay: Int)

    constructor() : this(LinkedHashMap())

    /** Changes since the last [markSaved], so the app can write the file every few changes. */
    var unsavedChanges = 0
        private set

    val size: Int get() = entries.size

    /**
     * Counts one typing of [word]. Ignored unless it is 3 to 30 letters or apostrophes and [isKnown] says it is not
     * already in the main list. [today] is any number that grows by one a day. Returns true if anything changed.
     */
    fun learn(word: String, today: Int, isKnown: (String) -> Boolean): Boolean {
        if (word.length < MIN_LENGTH || word.length > MAX_LENGTH) return false
        if (!word.all { it.isLetter() || it == '\'' } || word.first() == '\'' || word.last() == '\'') return false
        val key = word.lowercase()
        if (isKnown(key)) return false
        val e = entries[key]
        // A word typed in capitals only because the case toggle was on must not turn the stored form into capitals.
        val allCaps = word.length > 1 && word == word.uppercase()
        if (e == null) {
            entries[key] = Entry(if (allCaps) key else word, 1, today)
            if (entries.size > CAP) evict()
        } else {
            e.count++
            e.lastUsedDay = today
            if (!allCaps) e.form = word
        }
        unsavedChanges++
        return true
    }

    /** Learned words (typed at least [MIN_COUNT] times) that start with [prefix] in any case, most used first. */
    fun suggest(prefix: String, max: Int): List<String> {
        if (prefix.isEmpty() || max <= 0) return emptyList()
        val p = prefix.lowercase()
        return entries.entries.asSequence()
            .filter { it.value.count >= MIN_COUNT && it.key.startsWith(p) }
            .sortedWith(compareByDescending<Map.Entry<String, Entry>> { it.value.count }
                .thenByDescending { it.value.lastUsedDay }.thenBy { it.key })
            .take(max).map { it.value.form }.toList()
    }

    /** What the Learned words screen lists: the words that are suggested, in alphabetical order. */
    fun listed(): List<String> =
        entries.entries.filter { it.value.count >= MIN_COUNT }.sortedBy { it.key }.map { it.value.form }

    /** Forgets a word, whatever its case. Returns true if it was there. */
    fun remove(word: String): Boolean {
        val gone = entries.remove(word.lowercase()) != null
        if (gone) unsavedChanges++
        return gone
    }

    fun clear() {
        if (entries.isNotEmpty()) unsavedChanges++
        entries.clear()
    }

    fun markSaved() { unsavedChanges = 0 }

    private fun evict() {
        val worst = entries.entries.minWithOrNull(compareBy<Map.Entry<String, Entry>> { it.value.count }.thenBy { it.value.lastUsedDay })
        if (worst != null) entries.remove(worst.key)
    }

    /** One line per word: `word count day`. */
    fun toText(): String = buildString {
        for (e in entries.values) append(e.form).append(' ').append(e.count).append(' ').append(e.lastUsedDay).append('\n')
    }

    companion object {
        const val MIN_LENGTH = 3
        const val MAX_LENGTH = 30
        const val MIN_COUNT = 2
        const val CAP = 2000

        /** Reads [toText] output. Lines that do not make sense are skipped; the cap is enforced. */
        fun fromText(text: String): LearnedWords {
            val result = LearnedWords()
            for (line in text.lineSequence()) {
                val parts = line.trim().split(' ')
                if (parts.size != 3) continue
                val count = parts[1].toIntOrNull() ?: continue
                val day = parts[2].toIntOrNull() ?: continue
                val word = parts[0]
                if (count < 1 || word.length < MIN_LENGTH || word.length > MAX_LENGTH) continue
                if (!word.all { it.isLetter() || it == '\'' }) continue
                result.entries[word.lowercase()] = Entry(word, count, day)
                if (result.entries.size > CAP) result.evict()
            }
            result.unsavedChanges = 0
            return result
        }
    }
}
