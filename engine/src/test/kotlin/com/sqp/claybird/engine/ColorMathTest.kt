package com.sqp.claybird.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ColorMathTest {
    @Test fun mixEndsAndMiddle() {
        val a = ColorMath.rgb(0, 100, 200)
        val b = ColorMath.rgb(100, 200, 0)
        assertEquals(a, ColorMath.mix(a, b, 0f))
        assertEquals(b, ColorMath.mix(a, b, 1f))
        assertEquals(ColorMath.rgb(50, 150, 100), ColorMath.mix(a, b, 0.5f))
    }

    @Test fun defaultsAreDark() {
        assertFalse(ColorMath.isLight(KeyColors.BACKGROUND_DEFAULT))
        assertTrue(ColorMath.isLight(KeyColors.FOREGROUND_DEFAULT))
        assertTrue(ColorMath.isLight(ColorMath.rgb(222, 215, 202)))
    }

    @Test fun defaultKeyColorsAreDarkAndDistinct() {
        assertFalse(ColorMath.isLight(KeyColors.KEY_DEFAULT))
        assertFalse(ColorMath.isLight(KeyColors.FUNCTION_DEFAULT))
        assertTrue(KeyColors.KEY_DEFAULT != KeyColors.FUNCTION_DEFAULT)
        assertTrue((KeyColors.KEY_DEFAULT and 255) > (KeyColors.BACKGROUND_DEFAULT and 255))
    }

    @Test fun hexParsing() {
        assertEquals(ColorMath.rgb(255, 0, 128), ColorMath.parseHex("#ff0080"))
        assertEquals(ColorMath.rgb(255, 0, 128), ColorMath.parseHex("FF0080"))
        assertEquals(ColorMath.rgb(17, 34, 51), ColorMath.parseHex("#123"))
        assertEquals(null, ColorMath.parseHex("#12"))
        assertEquals(null, ColorMath.parseHex("zzzzzz"))
        assertEquals("#FF0080", ColorMath.toHex(ColorMath.rgb(255, 0, 128)))
    }
}
