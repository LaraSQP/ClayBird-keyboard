package com.sqp.claybird

import android.inputmethodservice.InputMethodService
import android.util.Log
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.os.SystemClock
import android.view.inputmethod.InputConnection
import com.sqp.claybird.engine.Action
import com.sqp.claybird.engine.Completer
import com.sqp.claybird.engine.DoubleSpace
import com.sqp.claybird.engine.PadId
import com.sqp.claybird.engine.Suggestions
import com.sqp.claybird.engine.TextRules
import com.sqp.claybird.engine.WordIndex

/**
 * M4: shows the four pads (see [KeyboardView]), types what the keys ask for and fills the suggestion bar.
 */
class ClayBirdService : InputMethodService() {

    @Volatile var words: WordIndex? = null
        private set

    private var completer: Completer? = null
    private var suggestionsOn = false
    private var learningOn = false
    private lateinit var prefs: Prefs
    private var keyboard: KeyboardView? = null
    private var lastSpaceAt = 0L

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        Thread {
            // A failure here must never take the keyboard down: log it and carry on without suggestions.
            try {
                val bytes = assets.open("words-en.idx").use { it.readBytes() }
                val index = WordIndex.load(bytes)
                val shown = Suggestions.parseCapitalize(assets.open("capitalize-en.txt").use { String(it.readBytes()) })
                words = index
                LearnedStore.ensureLoaded(this)
                completer = Completer(index, shown).also { it.learned = LearnedStore; it.usage = LearnedStore }
                keyboard?.post { refreshSuggestions() }
                Log.i(TAG, "word index loaded: ${words?.size} words")
            } catch (e: Exception) {
                Log.e(TAG, "could not load the word index", e)
            }
        }.start()
    }

    // Always show the keyboard, even when Android thinks a hardware keyboard is attached. The emulator
    // reports one by default (its "Enable keyboard input" setting), which otherwise hides on-screen keyboards.
    override fun onEvaluateInputViewShown(): Boolean = true

    override fun onCreateInputView(): View {
        Log.i(TAG, "onCreateInputView")
        return KeyboardView(this).also { it.onAction = ::perform; it.onSuggestion = ::pick; keyboard = it }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // A new field starts on the letter pad in lower case, or on the number pad for number, phone and date fields.
        if (!restarting) keyboard?.reset(startPad(info))
        lastSpaceAt = 0L
        suggestionsOn = suggestionsAllowed(info)
        learningOn = suggestionsOn && learningAllowed(info)
        refreshSuggestions()
    }

    override fun onUpdateSelection(oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candStart: Int, candEnd: Int) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candStart, candEnd)
        refreshSuggestions()
    }

    override fun onFinishInput() {
        super.onFinishInput()
        LearnedStore.flush()
    }

    /** Words are learned only in plain text fields: not in email, address or password fields, and not where the app asks for no personalized learning. */
    private fun learningAllowed(info: EditorInfo?): Boolean {
        val variation = (info?.inputType ?: 0) and InputType.TYPE_MASK_VARIATION
        if (((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0) return false
        return variation != InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS &&
            variation != InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS &&
            variation != InputType.TYPE_TEXT_VARIATION_URI
    }

    /** A space, enter or punctuation ends the word before the cursor: count it. Letters, apostrophes and digits do not end it. */
    private fun learnWordBefore(ic: InputConnection, action: Action) {
        if (!learningOn || !prefs.learnWords) return
        val ends = when (action) {
            Action.Space, Action.Enter -> true
            is Action.Insert -> action.text.length == 1 && !action.text[0].isLetterOrDigit() && action.text[0] != '\''
            else -> false
        }
        if (!ends) return
        val index = words ?: return
        val word = Suggestions.prefixBefore(ic.getTextBeforeCursor(MAX_LOOKBACK, 0) ?: return)
        if (word.isEmpty()) return
        // A word of the main list moves up the list with use; any other word is learned (from its second typing).
        if (index.rankOf(word.lowercase()) >= 0) LearnedStore.recordUse(word) else LearnedStore.learn(word) { index.rankOf(it) >= 0 }
    }

    private fun startPad(info: EditorInfo?): PadId = when ((info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS) {
        InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_PHONE, InputType.TYPE_CLASS_DATETIME -> PadId.NUMBER
        else -> PadId.LETTER
    }

    /** Text fields only, and never in password fields. */
    private fun suggestionsAllowed(info: EditorInfo?): Boolean {
        val type = info?.inputType ?: return false
        val cls = type and InputType.TYPE_MASK_CLASS
        val variation = type and InputType.TYPE_MASK_VARIATION
        if (cls != InputType.TYPE_CLASS_TEXT) return false
        return variation != InputType.TYPE_TEXT_VARIATION_PASSWORD &&
            variation != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD &&
            variation != InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
    }

    private fun refreshSuggestions() {
        val view = keyboard ?: return
        val c = completer
        val before = if (suggestionsOn && c != null) currentInputConnection?.getTextBeforeCursor(MAX_LOOKBACK, 0) else null
        view.setSuggestions(if (before == null || c == null) emptyList() else c.suggest(before))
    }

    /** A tap on a suggestion: the word being typed becomes the suggestion, followed by a space. No autocorrect otherwise. */
    private fun pick(text: String) {
        val ic = currentInputConnection ?: return
        val prefix = Suggestions.prefixBefore(ic.getTextBeforeCursor(MAX_LOOKBACK, 0) ?: "")
        if (prefix.isEmpty()) return
        lastSpaceAt = 0L
        val index = words
        if (learningOn && prefs.learnWords && index != null && index.rankOf(text.lowercase()) >= 0) LearnedStore.recordUse(text)
        ic.beginBatchEdit()
        ic.deleteSurroundingText(prefix.length, 0)
        ic.commitText("$text ", 1)
        ic.endBatchEdit()
        refreshSuggestions()
    }

    private fun perform(action: Action) {
        val ic = currentInputConnection ?: return
        if (action != Action.Space) lastSpaceAt = 0L
        learnWordBefore(ic, action)
        when (action) {
            Action.Space -> space(ic)
            is Action.Insert -> ic.commitText(action.text, 1)
            Action.Backspace -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            Action.DeleteWord -> {
                val n = TextRules.wordStartOffset(ic.getTextBeforeCursor(MAX_LOOKBACK, 0) ?: "")
                if (n > 0) ic.deleteSurroundingText(n, 0) else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            }
            Action.DeleteAll -> ic.deleteSurroundingText(ALL, ALL)
            Action.Enter -> enter(ic)
            Action.CursorToWordStart -> {
                val n = TextRules.wordStartOffset(ic.getTextBeforeCursor(MAX_LOOKBACK, 0) ?: "")
                ic.beginBatchEdit()
                repeat(n) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT) }
                ic.endBatchEdit()
            }
            Action.Undo -> {
                // Ctrl+Z is the text field's own undo; it undoes the last typing, deletion or paste in that field.
                val now = SystemClock.uptimeMillis()
                for (down in listOf(true, false)) ic.sendKeyEvent(KeyEvent(now, now, if (down) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, KeyEvent.KEYCODE_Z, 0, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON))
            }
            Action.OpenSettings -> startActivity(
                android.content.Intent(this, SettingsActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            is Action.SwitchPad, Action.ToggleCase -> {} // handled by the keyboard view itself
            is Action.NotYet -> Log.i(TAG, "not available yet: ${action.what}")
        }
        refreshSuggestions()
    }

    /** Two space taps within 300 ms: the first space becomes ", ". Not after punctuation or in an empty field. */
    private fun space(ic: InputConnection) {
        val now = SystemClock.uptimeMillis()
        if (lastSpaceAt != 0L && now - lastSpaceAt <= DoubleSpace.MAX_GAP_MS &&
            DoubleSpace.makesComma(ic.getTextBeforeCursor(2, 0) ?: "")
        ) {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(1, 0)
            ic.commitText(", ", 1)
            ic.endBatchEdit()
            lastSpaceAt = 0L
            return
        }
        ic.commitText(" ", 1)
        lastSpaceAt = now
    }

    /** Follows the field's action (send, search, go, next, done); multi-line fields and fields without one get a new line. */
    private fun enter(ic: InputConnection) {
        val info = currentInputEditorInfo
        val imeAction = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val multiLine = ((info?.inputType ?: 0) and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        val noAction = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (multiLine || noAction || imeAction == EditorInfo.IME_ACTION_NONE || imeAction == EditorInfo.IME_ACTION_UNSPECIFIED) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        } else {
            ic.performEditorAction(imeAction)
        }
    }

    private companion object {
        const val TAG = "ClayBird"
        const val MAX_LOOKBACK = 200
        const val ALL = 1_000_000
    }
}
