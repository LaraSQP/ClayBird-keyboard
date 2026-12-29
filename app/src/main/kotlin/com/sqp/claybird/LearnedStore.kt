package com.sqp.claybird

import android.content.Context
import android.util.Log
import com.sqp.claybird.engine.LearnedSource
import com.sqp.claybird.engine.LearnedWords
import com.sqp.claybird.engine.UsageCounts
import com.sqp.claybird.engine.UsageSource
import java.io.File
import java.util.concurrent.Executors

/**
 * The one copy of the learned words and of how often each word of the main list is used, shared by the keyboard and the
 * settings screen (both run in this app's process). Kept in the app's private storage (`learned-en.txt` and
 * `usage-en.txt`), never sent anywhere: the app has no internet permission. "Clear all" empties both.
 * All access is locked, and the file is written on a background thread, never on a key press.
 */
object LearnedStore : LearnedSource, UsageSource {
    private const val FILE = "learned-en.txt"
    private const val USAGE_FILE = "usage-en.txt"
    private const val SAVE_EVERY = 5
    private const val TAG = "ClayBird"

    private val lock = Any()
    private var words = LearnedWords()
    private var usage = UsageCounts()
    private var file: File? = null
    private var usageFile: File? = null
    private val io = Executors.newSingleThreadExecutor()

    /** Reads the file once. Safe to call again and from any thread. */
    fun ensureLoaded(context: Context) {
        synchronized(lock) { loadLocked(context) }
    }

    private fun loadLocked(context: Context) {
        if (file != null) return
        val f = File(context.applicationContext.filesDir, FILE)
        file = f
        try {
            if (f.exists()) words = LearnedWords.fromText(f.readText())
            Log.i(TAG, "learned words loaded: ${words.size}")
        } catch (e: Exception) {
            Log.e(TAG, "could not read the learned words", e)
        }
        val u = File(context.applicationContext.filesDir, USAGE_FILE)
        usageFile = u
        try {
            if (u.exists()) usage = UsageCounts.fromText(u.readText())
            Log.i(TAG, "used words loaded: ${usage.size}")
        } catch (e: Exception) {
            Log.e(TAG, "could not read the word usage", e)
        }
    }

    override fun suggest(prefix: String, max: Int): List<String> = synchronized(lock) { words.suggest(prefix, max) }

    override fun count(word: String): Int = synchronized(lock) { usage.count(word) }

    override fun withPrefix(prefix: String): Map<String, Int> = synchronized(lock) { usage.withPrefix(prefix) }

    /** Counts one use (typed or picked) of a word of the main list, which moves it up the list. */
    fun recordUse(word: String) = synchronized(lock) {
        usage.record(word, (System.currentTimeMillis() / 86_400_000L).toInt())
        if (usage.unsavedChanges + words.unsavedChanges >= SAVE_EVERY) saveLocked()
    }

    /** Whether there is anything for "Clear all" to clear. */
    fun hasAnything(): Boolean = synchronized(lock) { words.size > 0 || usage.size > 0 }

    /** The words the Learned words screen lists. */
    fun listed(): List<String> = synchronized(lock) { words.listed() }

    /** Counts a typed word. [isKnown] says whether the main list already has it. */
    fun learn(word: String, isKnown: (String) -> Boolean) = synchronized(lock) {
        val today = (System.currentTimeMillis() / 86_400_000L).toInt()
        if (words.learn(word, today, isKnown) && words.unsavedChanges >= SAVE_EVERY) saveLocked()
    }

    fun remove(word: String) = synchronized(lock) { if (words.remove(word)) saveLocked() }

    fun clear() = synchronized(lock) { words.clear(); usage.clear(); saveLocked() }

    /** Writes any changes not yet saved (when a text field is left). */
    fun flush() = synchronized(lock) { if (words.unsavedChanges > 0 || usage.unsavedChanges > 0) saveLocked() }

    private fun saveLocked() {
        val f = file ?: return
        val text = words.toText()
        words.markSaved()
        val u = usageFile
        val usageText = usage.toText()
        usage.markSaved()
        io.execute {
            write(f, FILE, text)
            if (u != null) write(u, USAGE_FILE, usageText)
        }
    }

    private fun write(f: File, name: String, text: String) {
        try {
            val tmp = File(f.parentFile, "$name.tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(f)) { f.writeText(text); tmp.delete() }
        } catch (e: Exception) {
            Log.e(TAG, "could not save $name", e)
        }
    }
}
