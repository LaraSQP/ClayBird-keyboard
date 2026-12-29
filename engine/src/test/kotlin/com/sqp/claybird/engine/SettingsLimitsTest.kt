package com.sqp.claybird.engine

import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsLimitsTest {
    @Test fun defaultsAddUpTo23Percent() {
        // 3 x 6.0 + 3.0 + the 2.0 bottom gap
        assertEquals(23.0f, SettingsLimits.keyboardShare(SettingsLimits.CELL_DEFAULT, SettingsLimits.BAR_DEFAULT, SettingsLimits.GAP_DEFAULT), 0.0001f)
    }

    @Test fun extremes() {
        assertEquals(40.0f, SettingsLimits.keyboardShare(SettingsLimits.CELL_MAX, SettingsLimits.BAR_MAX, SettingsLimits.GAP_MAX), 0.0001f) // 27 + 5 + 8
        assertEquals(14.0f, SettingsLimits.keyboardShare(SettingsLimits.CELL_MIN, SettingsLimits.BAR_MIN, SettingsLimits.GAP_MIN), 0.0001f)
    }

    @Test fun tenthsRoundTrip() {
        for (t in 40..90) assertEquals(t, SettingsLimits.percentToTenths(SettingsLimits.tenthsToPercent(t)))
    }

    @Test fun typedNumbers() {
        assertEquals(65, SettingsLimits.parseTyped("6.5", true, 40, 90))
        assertEquals(65, SettingsLimits.parseTyped(" 6,5 ", true, 40, 90))
        assertEquals(90, SettingsLimits.parseTyped("12", true, 40, 90))
        assertEquals(40, SettingsLimits.parseTyped("0", true, 40, 90))
        assertEquals(30, SettingsLimits.parseTyped("30", false, 12, 44))
        assertEquals(44, SettingsLimits.parseTyped("99", false, 12, 44))
        assertEquals(null, SettingsLimits.parseTyped("", false, 12, 44))
        assertEquals(null, SettingsLimits.parseTyped("abc", false, 12, 44))
    }
}
