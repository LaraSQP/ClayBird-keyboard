package com.sqp.claybird.engine

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer

/**
 * Ready-to-load word index: words sorted by plain byte order, with each word's rank
 * (its line number in data/words-en.txt, 0 = most common).
 *
 * File layout, all numbers big-endian 4-byte ints:
 *   magic "CBWI", count, blockSize,
 *   block: every word as UTF-8 followed by a 0 byte, sorted,
 *   starts[count]: offset of each word inside the block,
 *   ranks[count]: rank of each word, in the same sorted order.
 */
class WordIndex private constructor(
    private val block: ByteArray,
    private val starts: IntArray,
    private val ranks: IntArray,
) {
    val size: Int get() = starts.size

    fun word(i: Int): String {
        val s = starts[i]
        var e = s
        while (block[e].toInt() != 0) e++
        return String(block, s, e - s, Charsets.UTF_8)
    }

    /** Up to [max] words starting with [prefix] (case-insensitive), best rank first. */
    fun suggest(prefix: String, max: Int = 5): List<String> {
        if (prefix.isEmpty()) return emptyList()
        val p = prefix.lowercase().toByteArray(Charsets.UTF_8)
        var i = lowerBound(p)
        val bestIdx = IntArray(max) { -1 }
        val bestRank = IntArray(max) { Int.MAX_VALUE }
        var n = 0
        while (i < starts.size && startsWith(i, p)) {
            val r = ranks[i]
            if (n < max || r < bestRank[n - 1]) {
                var j = if (n < max) n++ else n - 1
                while (j > 0 && bestRank[j - 1] > r) {
                    bestRank[j] = bestRank[j - 1]; bestIdx[j] = bestIdx[j - 1]; j--
                }
                bestRank[j] = r; bestIdx[j] = i
            }
            i++
        }
        return (0 until n).map { word(bestIdx[it]) }
    }

    /** Offset of word [i] inside the block (for fast scans: see [Slips]); read bytes with [byteAt] until a 0. */
    fun startOf(i: Int): Int = starts[i]

    fun byteAt(offset: Int): Int = block[offset].toInt() and 0xFF

    fun rankAt(i: Int): Int = ranks[i]

    /** Rank of an exact word, or -1. */
    fun rankOf(word: String): Int {
        val p = word.lowercase().toByteArray(Charsets.UTF_8)
        val i = lowerBound(p)
        return if (i < starts.size && compare(i, p) == 0) ranks[i] else -1
    }

    // First index whose word is >= p, comparing unsigned bytes.
    private fun lowerBound(p: ByteArray): Int {
        var lo = 0
        var hi = starts.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (compareWordTo(mid, p) < 0) lo = mid + 1 else hi = mid
        }
        return lo
    }

    // Compare word i with p over p's length; a word longer than p that starts with p counts as equal.
    private fun compareWordTo(i: Int, p: ByteArray): Int {
        val s = starts[i]
        for (k in p.indices) {
            val a = block[s + k].toInt() and 0xFF
            val b = p[k].toInt() and 0xFF
            if (a == 0) return -1 // word ended: shorter than p, so smaller
            if (a != b) return a - b
        }
        return 0
    }

    private fun startsWith(i: Int, p: ByteArray) = compareWordTo(i, p) == 0

    private fun compare(i: Int, p: ByteArray): Int {
        val c = compareWordTo(i, p)
        if (c != 0) return c
        return if (block[starts[i] + p.size].toInt() == 0) 0 else 1
    }

    companion object {
        private val MAGIC = byteArrayOf('C'.code.toByte(), 'B'.code.toByte(), 'W'.code.toByte(), 'I'.code.toByte())

        /** Build the index bytes from words in rank order (most common first). */
        fun build(words: List<String>): ByteArray {
            val enc = words.map { it.lowercase().toByteArray(Charsets.UTF_8) }
            val order = enc.indices.sortedWith { a, b -> compareBytes(enc[a], enc[b]) }
            val block = ByteArrayOutputStream()
            val starts = IntArray(words.size)
            val ranks = IntArray(words.size)
            for ((pos, rank) in order.withIndex()) {
                starts[pos] = block.size()
                ranks[pos] = rank
                block.write(enc[rank])
                block.write(0)
            }
            val out = ByteArrayOutputStream()
            DataOutputStream(out).use { d ->
                d.write(MAGIC)
                d.writeInt(words.size)
                d.writeInt(block.size())
                block.writeTo(d)
                starts.forEach { d.writeInt(it) }
                ranks.forEach { d.writeInt(it) }
            }
            return out.toByteArray()
        }

        fun load(bytes: ByteArray): WordIndex {
            val b = ByteBuffer.wrap(bytes)
            val magic = ByteArray(4).also { b.get(it) }
            require(magic.contentEquals(MAGIC)) { "Not a ClayBird word index" }
            val count = b.int
            val blockSize = b.int
            val block = ByteArray(blockSize).also { b.get(it) }
            val starts = IntArray(count).also { b.asIntBuffer().get(it); b.position(b.position() + 4 * count) }
            val ranks = IntArray(count).also { b.asIntBuffer().get(it) }
            return WordIndex(block, starts, ranks)
        }

        private fun compareBytes(a: ByteArray, b: ByteArray): Int {
            val n = minOf(a.size, b.size)
            for (k in 0 until n) {
                val d = (a[k].toInt() and 0xFF) - (b[k].toInt() and 0xFF)
                if (d != 0) return d
            }
            return a.size - b.size
        }
    }
}
