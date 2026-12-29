package com.sqp.claybird.engine

/** Colour helpers for the colour settings. Colours are ARGB ints, as in Android. The alpha of the result is always opaque. */
object ColorMath {
    /** The colour [t] of the way from [a] to [b] (0 = a, 1 = b). */
    fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int): Int {
            val x = (a shr shift) and 0xFF
            val y = (b shr shift) and 0xFF
            return (x + (y - x) * t).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** True for a bright colour (relative brightness above one half). */
    fun isLight(c: Int): Boolean {
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        return (0.299 * r + 0.587 * g + 0.114 * b) > 127.5
    }

    /** `#RRGGBB`, `RRGGBB` or `#RGB` (any case) to an opaque colour, or null if the text is not a colour. */
    fun parseHex(text: String): Int? {
        var t = text.trim().removePrefix("#")
        if (t.length == 3) t = t.map { "$it$it" }.joinToString("")
        if (t.length != 6) return null
        val v = t.toIntOrNull(16) ?: return null
        return (0xFF shl 24) or v
    }

    fun toHex(c: Int): String = String.format("#%06X", c and 0xFFFFFF)

    fun rgb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

/** The five colour settings (defaults), and the colours worked out from them. */
object KeyColors {
    val BACKGROUND_DEFAULT = ColorMath.rgb(28, 26, 23)
    val FOREGROUND_DEFAULT = ColorMath.rgb(232, 226, 214)
    val KEY_DEFAULT = ColorMath.rgb(56, 53, 48)
    val FUNCTION_DEFAULT = ColorMath.rgb(46, 43, 39)
    val LINE_DEFAULT = ColorMath.rgb(96, 90, 80)

    /** The small characters in the key corners: the foreground, a little softer, as seen on the letter keys. */
    fun edgeText(foreground: Int, keyColor: Int) = ColorMath.mix(foreground, keyColor, 0.15f)

    /** The lines between suggestions: the line colour, softer. */
    fun barDivider(line: Int, background: Int) = ColorMath.mix(line, background, 0.5f)
}
