package com.sqp.claybird.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Checks on the [Pads] layouts. */
class LayoutTest {
    @Test fun everyLetterAppearsOnceOnTheLetterPad() {
        val letters = Pads.letter.rows.flatten().flatMap { listOf(it.center, it.tl, it.tr, it.bl, it.br) }
            .filterIsInstance<Label.Text>().map { it.text }.filter { it.length == 1 && it[0] in 'a'..'z' }
        assertEquals(('a'..'z').map { it.toString() }, letters.sorted())
    }

    @Test fun everyKeyHasACenterAndThePadsHaveTheSameFunctionKeys() {
        for (pad in Pads.all) assertTrue(pad.rows.flatten().all { it.center != null }, pad.id.name)
        for (pad in Pads.all) {
            assertEquals(Pads.letter.rows[1][3], pad.rows[1][3], "backspace key on ${pad.id}")
            assertEquals(Pads.letter.rows[2][3], pad.rows[2][3], "space key on ${pad.id}")
        }
    }
}
