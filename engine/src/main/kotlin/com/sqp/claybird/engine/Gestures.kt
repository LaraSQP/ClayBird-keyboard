package com.sqp.claybird.engine

import kotlin.math.abs

enum class Corner { TL, TR, BL, BR }

/** The swipe rule, rule 2. */
object Swipe {
    /** A swipe must move sideways by more than this share of the width of the key it starts on (default 25%). */
    const val MIN_SIDEWAYS_OF_CELL_WIDTH = 0.25f

    /** Minimum slope: at least 1 vertical pixel for every 2 horizontal pixels (the default). */
    const val MIN_SLOPE = 0.5f

    /**
     * The "angle" setting is how far a swipe may tilt away from the exact 45 degree diagonal toward the horizontal.
     * A swipe tilted further than that is a tap. Steep swipes are not limited, as decided in behavior.md.
     * Smaller means stricter. 18 degrees is about the 1:2 slope.
     */
    /** The looser detector: a movement within this many degrees of an axis (straight sideways or straight up/down) is a tap. */
    const val LOOSE_AXIS_DEGREES = 15.0

    /**
     * The looser swipe rule (the "Looser swipes" setting). The movement counts when its straight-line length is more
     * than [minLength] of the key width, in any direction except within [LOOSE_AXIS_DEGREES] of horizontal or vertical,
     * so a steep swipe counts as well as a diagonal one. The swipe angle setting is not used. The corner is chosen from
     * the signs of [dx] and [dy], as in [corner].
     */
    fun cornerLoose(dx: Float, dy: Float, cellWidth: Float, minLength: Float = MIN_SIDEWAYS_OF_CELL_WIDTH): Corner? {
        if (Math.hypot(dx.toDouble(), dy.toDouble()) <= minLength * cellWidth) return null
        val axis = Math.tan(Math.toRadians(LOOSE_AXIS_DEGREES)).toFloat()
        if (abs(dy) < axis * abs(dx) || abs(dx) < axis * abs(dy)) return null
        return when {
            dx < 0 && dy < 0 -> Corner.TL
            dx > 0 && dy < 0 -> Corner.TR
            dx < 0 -> Corner.BL
            else -> Corner.BR
        }
    }

    fun slopeForAngle(degreesOffDiagonal: Float): Float =
        Math.tan(Math.toRadians((45.0 - degreesOffDiagonal))).toFloat()

    /**
     * [dx], [dy] are the movement from touch down to touch up (screen coordinates, y grows downward).
     * Returns the corner the swipe leans toward, or null if it is a tap (too short, too flat).
     */
    fun corner(
        dx: Float,
        dy: Float,
        cellWidth: Float,
        minSideways: Float = MIN_SIDEWAYS_OF_CELL_WIDTH,
        minSlope: Float = MIN_SLOPE,
    ): Corner? {
        if (abs(dx) <= minSideways * cellWidth) return null
        if (abs(dy) < minSlope * abs(dx)) return null
        return when {
            dx < 0 && dy < 0 -> Corner.TL
            dx > 0 && dy < 0 -> Corner.TR
            dx < 0 -> Corner.BL
            else -> Corner.BR
        }
    }
}

/** What a key press asks the keyboard to do. */
sealed interface Action {
    data class Insert(val text: String) : Action
    /** The space key's tap (not a typed " " from elsewhere), so the double-space rule can see it. */
    data object Space : Action
    data object Backspace : Action
    data object DeleteWord : Action
    data object DeleteAll : Action
    data object Enter : Action
    data object CursorToWordStart : Action
    /** Undo the last edit in the field (Ctrl+Z). There is no redo. */
    data object Undo : Action
    data class SwitchPad(val pad: PadId) : Action
    data object ToggleCase : Action
    data object OpenSettings : Action
    /** Keys with no job (an empty key). */
    data class NotYet(val what: String) : Action
}

fun Key.at(corner: Corner): Label? = when (corner) {
    Corner.TL -> tl
    Corner.TR -> tr
    Corner.BL -> bl
    Corner.BR -> br
}

/** The en dash shown on a key is typed as a plain hyphen. Everything else is typed as shown. */
fun typedText(shown: String): String = if (shown == "–") "-" else shown

/** What a tap (corner == null) or a swipe toward [corner] does on the key at [row], [col] of this pad. */
fun Pad.action(row: Int, col: Int, corner: Corner?): Action {
    val key = rows[row][col]
    val label = corner?.let { key.at(it) } ?: key.center ?: return Action.NotYet("empty key")
    return when (label) {
        is Label.Icon -> when (label.id) {
            IconId.BACKSPACE -> Action.Backspace
            IconId.DELETE_WORD -> Action.DeleteWord
            IconId.DELETE_ALL -> Action.DeleteAll
            IconId.ENTER -> Action.Enter
            IconId.SPACE -> Action.Space
            IconId.CURSOR -> Action.CursorToWordStart
            IconId.UNDO -> Action.Undo
            IconId.CASE -> Action.ToggleCase
            IconId.EXTRA_PAD -> Action.SwitchPad(PadId.EXTRA)
            IconId.ABC -> Action.SwitchPad(PadId.LETTER)
            IconId.NUMBERS -> Action.SwitchPad(PadId.NUMBER)
            IconId.SETTINGS -> Action.OpenSettings
        }
        is Label.Text ->
            // The top-right key of every pad is the pad switcher: its "@" goes to the symbols pad, it is not typed.
            if (row == 0 && col == 3) Action.SwitchPad(PadId.SYMBOLS)
            else Action.Insert(typedText(label.text))
    }
}

/** The case toggle: capitalizes the letters a to z, on the pad and in what is typed. */
object CaseToggle {
    fun display(shown: String, upper: Boolean): String =
        if (upper && shown.length == 1 && shown[0] in 'a'..'z') shown.uppercase() else shown

    fun apply(action: Action, upper: Boolean): Action =
        if (action is Action.Insert) Action.Insert(display(action.text, upper)) else action
}

/**
 * The state behind the case toggle: lower, upper (ONE), caps lock. A swipe on the case key goes lower to upper; a second
 * swipe with nothing typed in between locks capitals (and overrides [autoLower]); any other swipe goes back to lower.
 * With [autoLower] on, upper drops back to lower once a letter is typed; with it off, upper stays until switched back.
 */
class CaseState(var autoLower: Boolean = false) {
    enum class Mode { LOWER, ONE, LOCK }

    var mode = Mode.LOWER
        private set
    private var justToggled = false

    val upper get() = mode != Mode.LOWER

    fun reset() { mode = Mode.LOWER; justToggled = false }

    /** The case key was swiped. */
    fun toggle() {
        mode = when {
            mode == Mode.LOWER -> Mode.ONE
            mode == Mode.ONE && justToggled -> Mode.LOCK
            else -> Mode.LOWER
        }
        justToggled = true
    }

    /** Anything else was done: a letter typed, a suggestion tapped, another key. Returns true if the case changed. */
    fun typed(letter: Boolean): Boolean {
        justToggled = false
        if (autoLower && mode == Mode.ONE && letter) { mode = Mode.LOWER; return true }
        return false
    }
}

/** Rule 3: two space taps within 300 ms type a comma and a space. */
object DoubleSpace {
    const val MAX_GAP_MS = 300L

    /**
     * [beforeCursor] is the text just before the cursor, ending with the first space.
     * True when the first space should become ", ": it follows a letter or digit, not punctuation or an empty field.
     */
    fun makesComma(beforeCursor: CharSequence): Boolean {
        val n = beforeCursor.length
        if (n < 2 || beforeCursor[n - 1] != ' ') return false
        return beforeCursor[n - 2].isLetterOrDigit()
    }
}
