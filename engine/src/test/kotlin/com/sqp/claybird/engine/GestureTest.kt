package com.sqp.claybird.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GestureTest {
    private val w = 100f

    @Test fun shortOrNoMovementIsATap() {
        assertNull(Swipe.corner(0f, 0f, w))
        assertNull(Swipe.corner(25f, 50f, w))   // exactly 25% is not more than 25%
        assertNull(Swipe.corner(-10f, -40f, w)) // steep but far too little sideways
    }

    @Test fun flatSwipesAreTaps() {
        assertNull(Swipe.corner(60f, 10f, w))   // slope 1:6
        assertNull(Swipe.corner(-60f, 29f, w))  // just under 1:2
    }

    @Test fun fourCorners() {
        assertEquals(Corner.TL, Swipe.corner(-40f, -40f, w))
        assertEquals(Corner.TR, Swipe.corner(40f, -40f, w))
        assertEquals(Corner.BL, Swipe.corner(-40f, 40f, w))
        assertEquals(Corner.BR, Swipe.corner(40f, 40f, w))
    }

    @Test fun minimumSlopeIsAllowedAndSteepLeaningSwipesCount() {
        assertEquals(Corner.TR, Swipe.corner(60f, -30f, w))   // exactly 1:2
        assertEquals(Corner.BL, Swipe.corner(-30f, 200f, w))  // near vertical but leans left enough
    }

    @Test fun angleSettingIsTheTiltOffTheDiagonalTowardHorizontal() {
        assertEquals(1.0f, Swipe.slopeForAngle(0f), 0.001f)       // exact diagonal only
        assertEquals(0.5f, Swipe.slopeForAngle(18.43f), 0.001f)   // 18.4 degrees is the old 1:2
        assertEquals(0.509f, Swipe.slopeForAngle(SettingsLimits.ANGLE_DEFAULT.toFloat()), 0.001f)
        val strict = Swipe.slopeForAngle(5f)
        val loose = Swipe.slopeForAngle(40f)
        assertNull(Swipe.corner(60f, 30f, 100f, minSlope = strict))               // 1:2 is too flat when strict
        assertEquals(Corner.BR, Swipe.corner(60f, 30f, 100f, minSlope = loose))   // and fine when loose
        assertEquals(Corner.BR, Swipe.corner(40f, 400f, 100f, minSlope = strict)) // steep swipes are never limited
    }

    @Test fun lengthSettingMovesTheThreshold() {
        assertEquals(Corner.BR, Swipe.corner(30f, 30f, 100f))                     // 30% is long enough at 25%...
        assertNull(Swipe.corner(30f, 30f, 100f, minSideways = 0.4f))              // ...but not at 40%
        assertEquals(Corner.BR, Swipe.corner(15f, 15f, 100f, minSideways = 0.1f))
    }

    private val letter = Pads.letter

    @Test fun actionsOnTheLetterPad() {
        assertEquals(Action.Insert("s"), letter.action(0, 0, null))
        assertEquals(Action.Insert("-"), letter.action(0, 0, Corner.TL))     // shown as a long dash, typed as a hyphen
        assertEquals(Action.Insert("w"), letter.action(0, 0, Corner.BR))
        assertEquals(Action.Insert("s"), letter.action(0, 0, Corner.TR))     // empty corner: the main character
        assertEquals(Action.Backspace, letter.action(1, 3, null))
        assertEquals(Action.DeleteWord, letter.action(1, 3, Corner.TR))
        assertEquals(Action.DeleteAll, letter.action(1, 3, Corner.BR))
        assertEquals(Action.Space, letter.action(2, 3, null))
        assertEquals(Action.CursorToWordStart, letter.action(2, 3, Corner.TR))
        assertEquals(Action.Enter, letter.action(2, 3, Corner.BR))
        assertEquals(Action.Undo, letter.action(2, 3, Corner.TL))
        for (pad in Pads.all) assertEquals(Action.Undo, pad.action(2, 3, Corner.TL))
        assertEquals(Action.Insert(","), letter.action(2, 2, Corner.BR))
        assertEquals(Action.OpenSettings, letter.action(2, 0, Corner.BL))
        assertEquals(Action.SwitchPad(PadId.NUMBER), letter.action(0, 3, null))
        assertEquals(Action.SwitchPad(PadId.SYMBOLS), letter.action(0, 3, Corner.BR))
        assertEquals(Action.ToggleCase, letter.action(0, 3, Corner.TR))
    }

    @Test fun padSwitchingKeys() {
        assertEquals(Action.SwitchPad(PadId.LETTER), Pads.number.action(0, 3, null))
        assertEquals(Action.SwitchPad(PadId.EXTRA), Pads.number.action(0, 3, Corner.TR))
        assertEquals(Action.SwitchPad(PadId.SYMBOLS), Pads.number.action(0, 3, Corner.BR))
        assertEquals(Action.SwitchPad(PadId.LETTER), Pads.symbols.action(0, 3, null))
        assertEquals(Action.SwitchPad(PadId.EXTRA), Pads.symbols.action(0, 3, Corner.TR))
        assertEquals(Action.SwitchPad(PadId.NUMBER), Pads.symbols.action(0, 3, Corner.BR))
        assertEquals(Action.SwitchPad(PadId.LETTER), Pads.extra.action(0, 3, null))
        assertEquals(Action.SwitchPad(PadId.NUMBER), Pads.extra.action(0, 3, Corner.TR))
        assertEquals(Action.SwitchPad(PadId.SYMBOLS), Pads.extra.action(0, 3, Corner.BR))
    }

    @Test fun hashAndAtAreTypedWhereTheyAreNotPadKeys() {
        assertEquals(Action.Insert("#"), Pads.symbols.action(2, 0, Corner.BL))
        assertEquals(Action.Insert("@"), Pads.symbols.action(1, 1, null))
        assertEquals(Action.Insert("|"), Pads.extra.action(0, 1, Corner.TL))
    }

    private fun typable(): Set<String> = buildSet {
        for (pad in Pads.all) for (r in 0..2) for (c in 0..3) for (corner in listOf(null) + Corner.entries) {
            when (val a = pad.action(r, c, corner)) {
                is Action.Insert -> add(a.text)
                Action.Space -> add(" ")
                else -> {}
            }
        }
    }

    @Test fun everyPrintableAsciiCharacterCanBeTyped() {
        val missing = (0x20..0x7E).map { it.toChar().toString() }.filter { it !in typable() && it.uppercase() !in typable() }
        // Capital letters come from the case toggle, not from keys of their own.
        assertEquals(emptyList(), missing.filter { it !in ('A'..'Z').map { c -> c.toString() } })
    }

    @Test fun caseToggleCapitalizesOnlyTheLetters() {
        assertEquals("S", CaseToggle.display("s", true))
        assertEquals("s", CaseToggle.display("s", false))
        assertEquals(".", CaseToggle.display(".", true))
        assertEquals("ß", CaseToggle.display("ß", true))
        assertEquals(Action.Insert("W"), CaseToggle.apply(Action.Insert("w"), true))
        assertEquals(Action.Backspace, CaseToggle.apply(Action.Backspace, true))
    }

    @Test fun caseStateAutoLowerAndCapsLock() {
        val c = CaseState(autoLower = true)
        c.toggle(); assertEquals(CaseState.Mode.ONE, c.mode)
        assertEquals(false, c.typed(false)); assertEquals(CaseState.Mode.ONE, c.mode)
        assertEquals(true, c.typed(true)); assertEquals(CaseState.Mode.LOWER, c.mode)
        c.toggle(); c.toggle(); assertEquals(CaseState.Mode.LOCK, c.mode)
        c.typed(true); assertEquals(CaseState.Mode.LOCK, c.mode)
        c.toggle(); assertEquals(CaseState.Mode.LOWER, c.mode)
        c.toggle(); c.typed(false); c.toggle(); assertEquals(CaseState.Mode.LOWER, c.mode)
        val off = CaseState(autoLower = false)
        off.toggle(); off.typed(true); assertEquals(CaseState.Mode.ONE, off.mode)
        off.toggle(); assertEquals(CaseState.Mode.LOWER, off.mode)
        off.toggle(); off.toggle(); assertEquals(CaseState.Mode.LOCK, off.mode)
    }

    @Test fun doubleSpaceMakesACommaAfterAWordOnly() {
        assertEquals(true, DoubleSpace.makesComma("hello "))
        assertEquals(true, DoubleSpace.makesComma("a1 "))
        assertEquals(false, DoubleSpace.makesComma("hello. "))
        assertEquals(false, DoubleSpace.makesComma("hello, "))
        assertEquals(false, DoubleSpace.makesComma(" "))
        assertEquals(false, DoubleSpace.makesComma(""))
        assertEquals(false, DoubleSpace.makesComma("hello"))
        assertEquals(false, DoubleSpace.makesComma("hello  "))
    }

    @Test fun wordBoundaries() {
        assertEquals(5, TextRules.wordStartOffset("hello world"))
        assertEquals(7, TextRules.wordStartOffset("hello world  "))
        assertEquals(1, TextRules.wordStartOffset("hello,"))
        assertEquals(5, TextRules.wordStartOffset("don't"))
        assertEquals(1, TextRules.wordStartOffset("a-b"))
        assertEquals(0, TextRules.wordStartOffset(""))
        assertEquals(3, TextRules.wordStartOffset("   "))
    }

    @Test fun looseDetectorUsesStraightLineLengthAndOnlyAxisMovesAreTaps() {
        // A steep swipe: too little sideways for the normal rule, but long enough in a straight line.
        assertNull(Swipe.corner(-25f, 90f, w))
        assertEquals(Corner.BL, Swipe.cornerLoose(-25f, 90f, w))
        // A flat swipe, about 20 degrees from horizontal: a tap normally, a corner when loose.
        assertNull(Swipe.corner(60f, 22f, w))
        assertEquals(Corner.BR, Swipe.cornerLoose(60f, 22f, w))
        // Within 15 degrees of an axis, or too short, is still a tap.
        assertNull(Swipe.cornerLoose(60f, 10f, w))
        assertNull(Swipe.cornerLoose(10f, -60f, w))
        assertNull(Swipe.cornerLoose(15f, 15f, w))
        assertEquals(Corner.TR, Swipe.cornerLoose(30f, -30f, w))
        assertEquals(Corner.TL, Swipe.cornerLoose(-60f, -30f, w))
    }
}
