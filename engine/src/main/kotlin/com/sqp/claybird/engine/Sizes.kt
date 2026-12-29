package com.sqp.claybird.engine

/** Defaults and ranges of the size settings. Heights are percent of the screen height. */
object SettingsLimits {
    const val CELL_DEFAULT = 6.0f
    const val CELL_MIN = 4.0f
    const val CELL_MAX = 9.0f
    const val BAR_DEFAULT = 3.0f
    const val BAR_MIN = 2.0f
    const val BAR_MAX = 5.0f
    const val STEP = 0.1f

    /** Empty, transparent row under the keys (percent of the screen height) that keeps the keys clear of the gesture bar. */
    const val GAP_DEFAULT = 2.0f
    const val GAP_MIN = 0.0f
    const val GAP_MAX = 8.0f

    const val MAIN_SP_DEFAULT = 30
    const val EDGE_SP_DEFAULT = 13
    const val SP_MIN = 12
    const val SP_MAX = 44

    const val ROWS = 3

    /** Swipe length: sideways movement needed, in percent of the key width. */
    const val LENGTH_DEFAULT = 25
    const val LENGTH_MIN = 10
    const val LENGTH_MAX = 50

    /** Key click volume, in percent of the phone's own click volume (100 = as the phone plays it). */
    const val CLICK_DEFAULT = 100
    const val CLICK_MIN = 0
    const val CLICK_MAX = 100

    /** Swipe angle: how far a swipe may tilt off the 45 degree diagonal toward horizontal, in degrees. */
    const val ANGLE_DEFAULT = 18
    const val ANGLE_MIN = 5
    const val ANGLE_MAX = 40

    /** Share of the screen height taken by the keyboard, in percent: three rows, the suggestion bar and the bottom gap. */
    fun keyboardShare(cellPct: Float, barPct: Float, gapPct: Float): Float = ROWS * cellPct + barPct + gapPct

    /** A slider position (0, 1, 2 ...) and its value in tenths of a percent, so no rounding errors build up. */
    fun tenthsToPercent(tenths: Int): Float = tenths / 10f
    fun percentToTenths(pct: Float): Int = Math.round(pct * 10f)

    /**
     * Reads a number typed into a setting. [tenths] is true for settings kept in tenths (heights), where "6.5" means 65.
     * Returns the value in the setting's own units clamped to [min]..[max], or null if the text is not a number.
     */
    fun parseTyped(text: String, tenths: Boolean, min: Int, max: Int): Int? {
        val x = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        if (x.isNaN() || x.isInfinite()) return null
        val units = Math.round(if (tenths) x * 10.0 else x).toInt()
        return units.coerceIn(min, max)
    }
}
