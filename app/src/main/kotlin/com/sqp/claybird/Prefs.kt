package com.sqp.claybird

import android.content.Context
import android.content.SharedPreferences
import com.sqp.claybird.engine.KeyColors
import com.sqp.claybird.engine.SettingsLimits

/** The user's size and bold settings. Saved as they change; the keyboard follows live. */
class Prefs(context: Context) {
    private val sp: SharedPreferences = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    // Heights are kept in tenths of a percent of the screen height so sliders map to whole numbers.
    var cellTenths: Int
        get() = sp.getInt("cell_tenths", SettingsLimits.percentToTenths(SettingsLimits.CELL_DEFAULT))
        set(v) = sp.edit().putInt("cell_tenths", v).apply()
    var barTenths: Int
        get() = sp.getInt("bar_tenths", SettingsLimits.percentToTenths(SettingsLimits.BAR_DEFAULT))
        set(v) = sp.edit().putInt("bar_tenths", v).apply()
    var gapTenths: Int
        get() = sp.getInt("gap_tenths", SettingsLimits.percentToTenths(SettingsLimits.GAP_DEFAULT))
        set(v) = sp.edit().putInt("gap_tenths", v).apply()
    var mainSp: Int
        get() = sp.getInt("main_sp", SettingsLimits.MAIN_SP_DEFAULT)
        set(v) = sp.edit().putInt("main_sp", v).apply()
    var edgeSp: Int
        get() = sp.getInt("edge_sp", SettingsLimits.EDGE_SP_DEFAULT)
        set(v) = sp.edit().putInt("edge_sp", v).apply()
    var boldMain: Boolean
        get() = sp.getBoolean("bold_main", false)
        set(v) = sp.edit().putBoolean("bold_main", v).apply()
    var boldEdge: Boolean
        get() = sp.getBoolean("bold_edge", false)
        set(v) = sp.edit().putBoolean("bold_edge", v).apply()

    var swipeLengthPct: Int
        get() = sp.getInt("swipe_length_pct", SettingsLimits.LENGTH_DEFAULT)
        set(v) = sp.edit().putInt("swipe_length_pct", v).apply()
    var swipeAngleDeg: Int
        get() = sp.getInt("swipe_angle_deg", SettingsLimits.ANGLE_DEFAULT)
        set(v) = sp.edit().putInt("swipe_angle_deg", v).apply()

    /** Training and debugging aid: draws the finger's path as a faint line that fades about 2 seconds after the finger lifts. */
    var showTrail: Boolean
        get() = sp.getBoolean("show_trail", false)
        set(v) = sp.edit().putBoolean("show_trail", v).apply()

    /** The looser swipe detector (straight-line length, only near-axis movement is a tap). Off by default: the normal rule. */
    var looseSwipes: Boolean
        get() = sp.getBoolean("loose_swipes", false)
        set(v) = sp.edit().putBoolean("loose_swipes", v).apply()

    var clickVolumePct: Int
        get() = sp.getInt("click_volume_pct", SettingsLimits.CLICK_DEFAULT)
        set(v) = sp.edit().putInt("click_volume_pct", v).apply()
    var learnWords: Boolean
        get() = sp.getBoolean("learn_words", true)
        set(v) = sp.edit().putBoolean("learn_words", v).apply()
    /** Off by default (the case toggle stays until switched back). On: one capital letter, then back to lower case; swipe the case key twice for caps lock. */
    var autoLower: Boolean
        get() = sp.getBoolean("auto_lower", false)
        set(v) = sp.edit().putBoolean("auto_lower", v).apply()
    var colorBackground: Int
        get() = sp.getInt("color_background", KeyColors.BACKGROUND_DEFAULT)
        set(v) = sp.edit().putInt("color_background", v).apply()
    var colorKey: Int
        get() = sp.getInt("color_key", KeyColors.KEY_DEFAULT)
        set(v) = sp.edit().putInt("color_key", v).apply()
    var colorFunction: Int
        get() = sp.getInt("color_function", KeyColors.FUNCTION_DEFAULT)
        set(v) = sp.edit().putInt("color_function", v).apply()
    var colorForeground: Int
        get() = sp.getInt("color_foreground", KeyColors.FOREGROUND_DEFAULT)
        set(v) = sp.edit().putInt("color_foreground", v).apply()
    var colorLine: Int
        get() = sp.getInt("color_line", KeyColors.LINE_DEFAULT)
        set(v) = sp.edit().putInt("color_line", v).apply()

    val cellPercent get() = SettingsLimits.tenthsToPercent(cellTenths)
    val barPercent get() = SettingsLimits.tenthsToPercent(barTenths)
    val gapPercent get() = SettingsLimits.tenthsToPercent(gapTenths)

    fun reset() = sp.edit().clear().apply()

    fun listen(l: SharedPreferences.OnSharedPreferenceChangeListener) = sp.registerOnSharedPreferenceChangeListener(l)
    fun unlisten(l: SharedPreferences.OnSharedPreferenceChangeListener) = sp.unregisterOnSharedPreferenceChangeListener(l)

    private companion object { const val NAME = "claybird_settings" }
}
