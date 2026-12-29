package com.sqp.claybird.engine

/** Function key pictures, drawn as icons by the app. */
enum class IconId { BACKSPACE, DELETE_WORD, DELETE_ALL, ENTER, SPACE, CURSOR, UNDO, CASE, EXTRA_PAD, SETTINGS, ABC, NUMBERS }

/** What is shown at one spot of a key: a character or an icon. */
sealed interface Label {
    data class Text(val text: String) : Label
    data class Icon(val id: IconId) : Label
}

/**
 * One key: the tap (center) and the four diagonal swipes.
 * Corners: tl = up-left, tr = up-right, bl = down-left, br = down-right.
 */
data class Key(
    val center: Label?,
    val tl: Label? = null,
    val tr: Label? = null,
    val bl: Label? = null,
    val br: Label? = null,
)

enum class PadId { LETTER, NUMBER, SYMBOLS, EXTRA }

/** One pad: 3 rows of 4 keys. */
class Pad(val id: PadId, val rows: List<List<Key>>)

/** The four pads. */
object Pads {
    private fun t(s: String) = Label.Text(s)
    private fun i(id: IconId) = Label.Icon(id)

    private val backspaceKey = Key(i(IconId.BACKSPACE), tr = i(IconId.DELETE_WORD), br = i(IconId.DELETE_ALL))
    private val spaceKey = Key(i(IconId.SPACE), tl = i(IconId.UNDO), tr = i(IconId.CURSOR), br = i(IconId.ENTER))

    val letter = Pad(PadId.LETTER, listOf(
        listOf(
            Key(t("s"), tl = t("–"), br = t("w")),
            Key(t("r"), bl = t("g"), br = t("q")),
            Key(t("o"), bl = t("u"), br = t("x")),
            Key(i(IconId.NUMBERS), tr = i(IconId.CASE), br = t("@")),
        ),
        listOf(
            Key(t("n"), tl = t("'"), tr = t("k"), br = t("m")),
            Key(t("h"), tl = t("j"), tr = t("b"), bl = t("v"), br = t("y")),
            Key(t("a"), tl = t("p"), bl = t("l"), br = t(".")),
            backspaceKey,
        ),
        listOf(
            Key(t("t"), tl = t("?"), tr = t("c"), bl = i(IconId.SETTINGS)),
            Key(t("i"), tl = t("f"), tr = t("z")),
            Key(t("e"), tl = t("d"), br = t(",")),
            spaceKey,
        ),
    ))

    val number = Pad(PadId.NUMBER, listOf(
        listOf(
            Key(t("1"), tl = t("%")),
            Key(t("2"), tl = t("("), tr = t(")")),
            Key(t("3"), tr = t("=")),
            Key(i(IconId.ABC), tr = i(IconId.EXTRA_PAD), br = t("@")),
        ),
        listOf(
            Key(t("4"), tl = t("¥"), bl = t(".")),
            Key(t("5")),
            Key(t("6"), tr = t("–")),
            backspaceKey,
        ),
        listOf(
            Key(t("7"), bl = t("+")),
            Key(t("8"), br = t("/")),
            Key(t("9"), tl = t("0"), br = t("*")),
            spaceKey,
        ),
    ))

    val symbols = Pad(PadId.SYMBOLS, listOf(
        listOf(
            Key(t("."), tl = t("("), tr = t(")"), bl = t("_")),
            Key(t(","), tl = t("<"), tr = t(">")),
            Key(t("?"), tl = t("["), tr = t("]"), br = t("&")),
            Key(i(IconId.ABC), tr = i(IconId.EXTRA_PAD), br = i(IconId.NUMBERS)),
        ),
        listOf(
            Key(t("!"), tl = t(":"), bl = t(";")),
            Key(t("@")),
            Key(t("–"), br = t("~")),
            backspaceKey,
        ),
        listOf(
            Key(t("/"), tl = t("\""), bl = t("#"), br = t("+")),
            Key(t("'"), bl = t("*"), br = t("%")),
            Key(t("="), tr = t("^"), bl = t("{"), br = t("}")),
            spaceKey,
        ),
    ))

    val extra = Pad(PadId.EXTRA, listOf(
        listOf(
            Key(t("$"), tl = t("€"), tr = t("£"), bl = t("¢")),
            Key(t("\\"), tl = t("|"), tr = t("`")),
            Key(t("…"), tl = t("•"), tr = t("·"), bl = t("¶"), br = t("§")),
            Key(i(IconId.ABC), tr = i(IconId.NUMBERS), br = t("@")),
        ),
        listOf(
            Key(t("°"), tl = t("±"), tr = t("µ"), bl = t("×"), br = t("÷")),
            Key(t("“"), tl = t("”"), tr = t("‘"), bl = t("’"), br = t("„")),
            Key(t("«"), tl = t("»"), tr = t("‹"), bl = t("›")),
            backspaceKey,
        ),
        listOf(
            Key(t("©"), tl = t("®"), tr = t("™"), bl = t("†"), br = t("‡")),
            Key(t("¿"), tl = t("¡"), tr = t("—")),
            Key(t("→"), tl = t("←"), tr = t("↑"), bl = t("↓"), br = t("↔")),
            spaceKey,
        ),
    ))

    fun get(id: PadId): Pad = when (id) {
        PadId.LETTER -> letter
        PadId.NUMBER -> number
        PadId.SYMBOLS -> symbols
        PadId.EXTRA -> extra
    }

    val all = listOf(letter, number, symbols, extra)
}
