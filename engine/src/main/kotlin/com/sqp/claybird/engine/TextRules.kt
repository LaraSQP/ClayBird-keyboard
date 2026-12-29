package com.sqp.claybird.engine

object TextRules {
    private fun isWordChar(c: Char) = c.isLetterOrDigit() || c == '\''

    /**
     * How many characters back the start of the word to the left of the cursor is, given the text before the cursor.
     * Spaces just before the cursor are skipped first; then a run of letters, digits and apostrophes, or else a run of punctuation.
     * Used by delete word and by the cursor key.
     */
    fun wordStartOffset(before: CharSequence): Int {
        var i = before.length
        while (i > 0 && before[i - 1].isWhitespace()) i--
        if (i == 0) return before.length
        val word = isWordChar(before[i - 1])
        while (i > 0 && !before[i - 1].isWhitespace() && isWordChar(before[i - 1]) == word) i--
        return before.length - i
    }
}
