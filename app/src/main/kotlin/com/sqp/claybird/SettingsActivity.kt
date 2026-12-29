package com.sqp.claybird

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.app.AlertDialog
import android.graphics.Color
import android.text.InputType
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import com.sqp.claybird.engine.KeyColors
import com.sqp.claybird.engine.SettingsLimits

/**
 * The settings screen. The real keyboard shows at the bottom while this screen is open, with a text
 * box to type in, so each change is judged on the real thing. Changes are saved at once; there is no Save button.
 */
class SettingsActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var readout: TextView
    private lateinit var breakdown: TextView
    private lateinit var notClayBird: LinearLayout
    private val refreshers = mutableListOf<() -> Unit>()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val screenHeightDp get() = resources.displayMetrics.heightPixels / resources.displayMetrics.density

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), 0)
            setBackgroundColor(0xFF121212.toInt())
        }

        // The box to try the keyboard in is on top; below it, pinned: the share of the screen the keyboard takes.
        root.addView(EditText(this).apply {
            setHint(R.string.settings_test_hint)
            isSingleLine = false
            minLines = 2
            gravity = Gravity.TOP
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(8) })

        readout = TextView(this).apply { textSize = 20f; setTypeface(typeface, android.graphics.Typeface.BOLD) }
        breakdown = TextView(this).apply { textSize = 13f; setTextColor(0xFFA0A0A0.toInt()) }
        root.addView(readout)
        root.addView(breakdown)

        notClayBird = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply { setText(R.string.settings_not_claybird); setTextColor(0xFFB00020.toInt()) })
            addView(Button(context).apply {
                setText(R.string.pick_keyboard)
                setOnClickListener { getSystemService(InputMethodManager::class.java).showInputMethodPicker() }
            })
        }
        root.addView(notClayBird)

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(8), 0, dp(24)) }
        fun dpOf(tenths: Int) = Math.round(screenHeightDp * tenths / 1000f)
        section(list, "Key size")
        list.addView(stepper(
            "Cell height (% of screen height)", SettingsLimits.percentToTenths(SettingsLimits.CELL_MIN), SettingsLimits.percentToTenths(SettingsLimits.CELL_MAX), true,
            get = { prefs.cellTenths }, set = { prefs.cellTenths = it }, suffix = { "about ${dpOf(it)} dp" },
        ))
        list.addView(stepper(
            "Suggestion bar height (% of screen height)", SettingsLimits.percentToTenths(SettingsLimits.BAR_MIN), SettingsLimits.percentToTenths(SettingsLimits.BAR_MAX), true,
            get = { prefs.barTenths }, set = { prefs.barTenths = it }, suffix = { "about ${dpOf(it)} dp" },
        ))
        list.addView(stepper(
            "Bottom gap (% of screen height)", SettingsLimits.percentToTenths(SettingsLimits.GAP_MIN), SettingsLimits.percentToTenths(SettingsLimits.GAP_MAX), true,
            get = { prefs.gapTenths }, set = { prefs.gapTenths = it }, suffix = { "about ${dpOf(it)} dp, clear of the gesture bar" },
        ))
        section(list, "Text")
        list.addView(stepper(
            "Main character size (sp)", SettingsLimits.SP_MIN, SettingsLimits.SP_MAX, false,
            get = { prefs.mainSp }, set = { prefs.mainSp = it }, suffix = { "scaled pixels" },
        ))
        list.addView(boldSwitch("Bold main characters", get = { prefs.boldMain }, set = { prefs.boldMain = it }))
        list.addView(stepper(
            "Edge character size (sp)", SettingsLimits.SP_MIN, SettingsLimits.SP_MAX, false,
            get = { prefs.edgeSp }, set = { prefs.edgeSp = it }, suffix = { "scaled pixels" },
        ))
        list.addView(boldSwitch("Bold edge characters", get = { prefs.boldEdge }, set = { prefs.boldEdge = it }))
        section(list, "Swipe")
        list.addView(stepper(
            "Swipe length (% of key width, smaller = shorter swipes count)", SettingsLimits.LENGTH_MIN, SettingsLimits.LENGTH_MAX, false,
            get = { prefs.swipeLengthPct }, set = { prefs.swipeLengthPct = it }, suffix = { "of the key width" },
        ))
        list.addView(stepper(
            "Swipe angle (degrees, smaller = stricter)", SettingsLimits.ANGLE_MIN, SettingsLimits.ANGLE_MAX, false,
            get = { prefs.swipeAngleDeg }, set = { prefs.swipeAngleDeg = it }, suffix = { "up to $it\u00B0 off the diagonal" },
        ))
        list.addView(boldSwitch("Looser swipe detector\n(but ignores the angle)", get = { prefs.looseSwipes }, set = { prefs.looseSwipes = it }))
        list.addView(boldSwitch("Show the finger's path\n(fades after 2s)", get = { prefs.showTrail }, set = { prefs.showTrail = it }))
        section(list, "Typing")
        list.addView(boldSwitch("Back to lower case after one capital\n(swipe the case key twice for caps lock)", get = { prefs.autoLower }, set = { prefs.autoLower = it }))
        section(list, "Sound")
        list.addView(stepper(
            "Key click volume (%, 0 = silent)", SettingsLimits.CLICK_MIN, SettingsLimits.CLICK_MAX, false,
            get = { prefs.clickVolumePct }, set = { prefs.clickVolumePct = it }, suffix = { if (it == 0) "silent" else "of the phone's click volume" },
        ))
        section(list, "Suggestions")
        list.addView(boldSwitch("Learn words I type", get = { prefs.learnWords }, set = { prefs.learnWords = it }))
        list.addView(Button(this).apply {
            text = "Learned words"
            setOnClickListener { startActivity(Intent(this@SettingsActivity, LearnedWordsActivity::class.java)) }
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8); bottomMargin = dp(8) })
        section(list, "Colors")
        list.addView(colorRow("Keyboard background", { prefs.colorBackground }, { prefs.colorBackground = it }, KeyColors.BACKGROUND_DEFAULT))
        list.addView(colorRow("Letter keys background", { prefs.colorKey }, { prefs.colorKey = it }, KeyColors.KEY_DEFAULT))
        list.addView(colorRow("Right column background", { prefs.colorFunction }, { prefs.colorFunction = it }, KeyColors.FUNCTION_DEFAULT))
        list.addView(colorRow("Foreground color (letters and icons)", { prefs.colorForeground }, { prefs.colorForeground = it }, KeyColors.FOREGROUND_DEFAULT))
        list.addView(colorRow("Line color (key outlines)", { prefs.colorLine }, { prefs.colorLine = it }, KeyColors.LINE_DEFAULT))
        divider(list)
        list.addView(Button(this).apply {
            setText(R.string.settings_reset)
            setOnClickListener { prefs.reset(); refreshAll() }
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(16) })
        addAbout(list)
        root.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        setContentView(root)
        root.setOnApplyWindowInsetsListener { v, insets ->
            // Keep the top clear of the status bar and camera cutout.
            val top = insets.getInsets(android.view.WindowInsets.Type.statusBars() or android.view.WindowInsets.Type.displayCutout())
            v.setPadding(dp(16), top.top + dp(8), dp(16), 0)
            insets
        }
        refreshAll()
    }

    /** A thin line with modest space around it, between groups of settings. */
    private fun divider(list: LinearLayout) {
        list.addView(View(this).apply { setBackgroundColor(0xFF3A3A3A.toInt()) },
            LinearLayout.LayoutParams(MATCH_PARENT, dp(1)).apply { topMargin = dp(20) })
    }

    /** A group heading: a divider, then the group's name in small bold capitals. */
    private fun section(list: LinearLayout, title: String) {
        divider(list)
        list.addView(TextView(this).apply {
            text = title.uppercase(); textSize = 13f; setTextColor(0xFF8AB4F8.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD); letterSpacing = 0.08f
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12) })
    }

    /** The About block at the bottom of the list: the big icon, name, version, license, warranty note and credits. */
    private fun addAbout(list: LinearLayout) {
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        val iconSize = resources.displayMetrics.widthPixels - dp(2 * 16 + 2 * 24)  // screen width less the list padding and some air
        fun line(text: CharSequence, sp: Float, bold: Boolean = false, color: Int = 0xFFA0A0A0.toInt()) = TextView(this).apply {
            this.text = text; textSize = sp; setTextColor(color); gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        list.addView(android.widget.ImageView(this).apply { setImageResource(R.mipmap.ic_launcher) },
            LinearLayout.LayoutParams(iconSize, iconSize).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(32) })
        list.addView(line(getString(R.string.app_name), 24f, bold = true, color = Color.WHITE),
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(16) })
        list.addView(line("Version $version", 16f), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(4) })
        list.addView(line(getString(R.string.about_license), 14f), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(16) })
        list.addView(line(getString(R.string.about_warranty), 14f), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(4) })
        list.addView(Button(this).apply {
            setText(R.string.about_notices)
            setOnClickListener { showNotices() }
        }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(16); bottomMargin = dp(24) })
    }

    /** The notices the licenses ask for: the MIT text (copied into the assets by the build from LICENSE) and `credits.txt`. */
    private fun showNotices() {
        fun asset(name: String) = assets.open(name).bufferedReader().use { it.readText().trim() }
        val text = "ClayBird\n\n" + asset("LICENSE.txt") + "\n\n\u2014\u2014\u2014\n\n" + asset("credits.txt")
        val body = TextView(this).apply { this.text = text; textSize = 13f; setPadding(dp(20), dp(8), dp(20), dp(8)); setTextIsSelectable(true) }
        AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK).setTitle(R.string.about_notices)
            .setView(ScrollView(this).apply { addView(body) })
            .setPositiveButton("Close", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        notClayBird.visibility = if (current.startsWith("$packageName/")) android.view.View.GONE else android.view.View.VISIBLE
    }

    private fun refreshAll() {
        refreshers.forEach { it() }
        updateReadout()
    }

    private fun updateReadout() {
        val cell = prefs.cellPercent
        val bar = prefs.barPercent
        val gap = prefs.gapPercent
        val share = SettingsLimits.keyboardShare(cell, bar, gap)
        readout.text = "Keyboard: %.1f%% of screen height".format(share)
        breakdown.text = "%d rows x %.1f%% + bar %.1f%% + bottom gap %.1f%%".format(SettingsLimits.ROWS, cell, bar, gap)
    }

    /**
     * One number setting: a large - button, a number you can type, and a large + button (hold to repeat).
     * Values are whole numbers in the setting's own units; [tenths] settings (heights) show one decimal.
     */
    private fun stepper(
        name: String, min: Int, max: Int, tenths: Boolean, get: () -> Int, set: (Int) -> Unit,
        suffix: (Int) -> String,
    ): LinearLayout {
        fun text(v: Int) = if (tenths) "%.1f".format(v / 10f) else v.toString()
        val note = TextView(this).apply { textSize = 14f; setTextColor(0xFFA0A0A0.toInt()); gravity = Gravity.CENTER_HORIZONTAL }
        val field = EditText(this).apply {
            inputType = if (tenths) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL else InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
            textSize = 22f
            imeOptions = EditorInfo.IME_ACTION_DONE
            setSelectAllOnFocus(true)
        }
        fun show(v: Int) {
            field.setText(text(v))
            note.text = suffix(v)
        }
        fun apply(v: Int) { val c = v.coerceIn(min, max); set(c); show(c); updateReadout() }
        fun commitTyped() {
            val v = SettingsLimits.parseTyped(field.text.toString(), tenths, min, max)
            if (v != null) apply(v) else show(get())
        }
        field.setOnEditorActionListener { _, _, _ -> commitTyped(); field.clearFocus(); true }
        field.setOnFocusChangeListener { _, focused -> if (!focused) commitTyped() }

        fun stepButton(label: String, delta: Int) = Button(this).apply {
            text = label; textSize = 26f
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val repeat = object : Runnable {
                override fun run() { apply(get() + delta); handler.postDelayed(this, 90) }
            }
            setOnTouchListener { v, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        field.clearFocus()
                        apply(get() + delta); handler.postDelayed(repeat, 400); v.isPressed = true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { handler.removeCallbacks(repeat); v.isPressed = false }
                }
                true
            }
        }
        refreshers += { show(get()) }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(stepButton("\u2212", -1), LinearLayout.LayoutParams(dp(72), dp(56)))
            addView(field, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(stepButton("+", 1), LinearLayout.LayoutParams(dp(72), dp(56)))
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(16), 0, 0)
            addView(TextView(context).apply { text = name; textSize = 16f })
            addView(row)
            addView(note, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { gravity = Gravity.CENTER })
        }
    }

    /** One colour setting: its name and a swatch. Tapping opens a picker with red, green and blue sliders. */
    private fun colorRow(name: String, get: () -> Int, set: (Int) -> Unit, default: Int): LinearLayout {
        val swatch = View(this)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            addView(TextView(context).apply { text = name; textSize = 16f }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(swatch, LinearLayout.LayoutParams(dp(48), dp(32)))
            setOnClickListener { pickColor(name, get, set, default) }
        }
        refreshers += { swatch.setBackgroundColor(get()) }
        return row
    }

    private fun pickColor(name: String, get: () -> Int, set: (Int) -> Unit, default: Int) {
        val box = LinearLayout(this).apply { gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(16), dp(8), dp(16), 0) }
        box.addView(ColorPickerView(this, get()) { set(it); refreshAll() })
        AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK).setTitle(name).setView(box)
            .setPositiveButton("Done", null)
            .setNeutralButton("Default") { _, _ -> set(default); refreshAll() }
            .show()
    }

    private fun boldSwitch(name: String, get: () -> Boolean, set: (Boolean) -> Unit): Switch {
        val sw = Switch(this).apply { text = name; textSize = 16f; setPadding(0, dp(14), 0, dp(14)) }
        sw.setOnCheckedChangeListener { _, checked -> set(checked) }
        refreshers += { sw.setOnCheckedChangeListener(null); sw.isChecked = get(); sw.setOnCheckedChangeListener { _, c -> set(c) } }
        return sw
    }
}
