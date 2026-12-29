package com.sqp.claybird

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets

/** Launcher screen: gets ClayBird enabled and gives a text box to try it in. Replaced by the real settings screen in M5. */
class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        // Every gap is set here, in dp, so the phone and the emulator look the same.
        fun add(v: android.view.View, top: Int = 12) =
            root.addView(v, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(top) })
        add(EditText(this).apply { setHint(R.string.test_hint); textSize = 18f }, top = 0)
        add(TextView(this).apply {
            setText(R.string.enable_steps); textSize = 18f
            setLineSpacing(0f, 1.3f)
        }, top = 20)
        add(Button(this).apply {
            setText(R.string.enable_keyboard)
            setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        }, top = 20)
        add(Button(this).apply {
            setText(R.string.pick_keyboard)
            setOnClickListener { getSystemService(InputMethodManager::class.java).showInputMethodPicker() }
        })
        add(Button(this).apply {
            setText(R.string.open_settings)
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
        })
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(root) }
        setContentView(scroll)
        // The app draws edge to edge: keep everything clear of the status bar, navigation bar and cutout.
        scroll.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsets.CONSUMED
        }
    }
}
