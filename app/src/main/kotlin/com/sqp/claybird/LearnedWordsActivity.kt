package com.sqp.claybird

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

/**
 * The words ClayBird has learned from typing. Tap a word to remove it; "Clear all" removes them all.
 * The words stay on the phone, in the app's private storage.
 */
class LearnedWordsActivity : Activity() {
    private lateinit var count: TextView
    private lateinit var list: ListView
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var clearAll: Button

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LearnedStore.ensureLoaded(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(16))
            setBackgroundColor(0xFF121212.toInt())
        }
        root.addView(TextView(this).apply { text = "Learned words"; textSize = 22f; setTypeface(typeface, android.graphics.Typeface.BOLD) })
        count = TextView(this).apply { textSize = 14f; setTextColor(0xFFA0A0A0.toInt()) }
        root.addView(count)
        root.addView(TextView(this).apply {
            text = "Tap a word to remove it. Words are kept only on this phone."
            textSize = 14f
            setTextColor(0xFFA0A0A0.toInt())
            setPadding(0, dp(4), 0, dp(8))
        })
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, ArrayList<String>())
        list = ListView(this).apply {
            this.adapter = this@LearnedWordsActivity.adapter
            setOnItemClickListener { _, _, position, _ -> confirmRemove(this@LearnedWordsActivity.adapter.getItem(position) ?: return@setOnItemClickListener) }
        }
        root.addView(list, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        root.addView(TextView(this).apply { id = android.R.id.empty; text = "Nothing learned yet. A new word is learned the second time you type it."; gravity = Gravity.CENTER })
        list.emptyView = root.findViewById(android.R.id.empty)
        clearAll = Button(this).apply { text = "Clear all"; setOnClickListener { confirmClear() } }
        root.addView(clearAll, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })
        setContentView(root)
        // Edge to edge: keep the content clear of the status bar, camera cutout and navigation bar.
        root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
            v.setPadding(dp(16) + bars.left, dp(8) + bars.top, dp(16) + bars.right, dp(16) + bars.bottom)
            insets
        }
        reload()
    }

    private fun reload() {
        val words = LearnedStore.listed()
        adapter.clear()
        adapter.addAll(words)
        count.text = if (words.size == 1) "1 word" else "${words.size} words"
        clearAll.isEnabled = LearnedStore.hasAnything()
    }

    private fun confirmRemove(word: String) {
        AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK).setTitle("Remove \"$word\"?")
            .setPositiveButton("Remove") { _, _ -> LearnedStore.remove(word); reload() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmClear() {
        AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK).setTitle("Remove all learned words?")
            .setMessage("This also forgets which words you use most. It cannot be undone.")
            .setPositiveButton("Clear all") { _, _ -> LearnedStore.clear(); reload() }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
