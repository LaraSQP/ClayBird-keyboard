package com.sqp.claybird.engine

/** How often the user has typed or picked each word of the main list; used to move often-used words up (see [Completer]). */
interface UsageSource {
    /** How many times [word] (lower case) was used, 0 if never. */
    fun count(word: String): Int

    /** Used words that start with [prefix] (any case), as lower case word to count. */
    fun withPrefix(prefix: String): Map<String, Int>
}

/**
 * The counts behind [UsageSource]. Only words that are in the main list are counted (the caller checks), and at most
 * [CAP] words are kept (the least used, then the oldest, are dropped first). No Android code: the app reads and
 * writes [toText] / [fromText]. Not thread safe: lock around it, as the app does.
 */
class UsageCounts private constructor(private val entries: LinkedHashMap<String, Entry>) : UsageSource {
    private class Entry(var count: Int, var lastUsedDay: Int)

    constructor() : this(LinkedHashMap())

    /** Changes since the last [markSaved], so the app can write the file every few changes. */
    var unsavedChanges = 0
        private set

    val size: Int get() = entries.size

    /** Counts one use of [word] (case ignored). [today] is any number that grows by one a day. */
    fun record(word: String, today: Int) {
        val key = word.lowercase()
        if (key.length < Suggestions.MIN_PREFIX || key.length > MAX_LENGTH) return
        val e = entries[key]
        if (e == null) {
            entries[key] = Entry(1, today)
            if (entries.size > CAP) evict()
        } else {
            e.count++
            e.lastUsedDay = today
        }
        unsavedChanges++
    }

    override fun count(word: String): Int = entries[word]?.count ?: 0

    override fun withPrefix(prefix: String): Map<String, Int> {
        val p = prefix.lowercase()
        val out = HashMap<String, Int>()
        for ((k, v) in entries) if (k.startsWith(p)) out[k] = v.count
        return out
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
        for ((k, e) in entries) append(k).append(' ').append(e.count).append(' ').append(e.lastUsedDay).append('\n')
    }

    companion object {
        const val CAP = 3000
        private const val MAX_LENGTH = 30

        /** Reads [toText] output. Lines that do not make sense are skipped; the cap is enforced. */
        fun fromText(text: String): UsageCounts {
            val result = UsageCounts()
            for (line in text.lineSequence()) {
                val parts = line.trim().split(' ')
                if (parts.size != 3) continue
                val count = parts[1].toIntOrNull() ?: continue
                val day = parts[2].toIntOrNull() ?: continue
                val word = parts[0]
                if (count < 1 || word.length < Suggestions.MIN_PREFIX || word.length > MAX_LENGTH) continue
                result.entries[word.lowercase()] = Entry(count, day)
                if (result.entries.size > CAP) result.evict()
            }
            result.unsavedChanges = 0
            return result
        }
    }
}
