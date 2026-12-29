package com.sqp.claybird

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.content.SharedPreferences
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.View
import android.util.Log
import android.view.MotionEvent
import com.sqp.claybird.engine.Action
import com.sqp.claybird.engine.CaseState
import com.sqp.claybird.engine.CaseToggle
import com.sqp.claybird.engine.KeyColors
import com.sqp.claybird.engine.IconId
import com.sqp.claybird.engine.Key
import com.sqp.claybird.engine.Label
import com.sqp.claybird.engine.Pad
import com.sqp.claybird.engine.PadId
import com.sqp.claybird.engine.Pads
import com.sqp.claybird.engine.Swipe
import com.sqp.claybird.engine.action

private const val TRAIL_MS = 2000L

/** Draws the suggestion bar and the letter pad and turns taps and swipes into [Action]s. */
class KeyboardView(context: Context) : View(context) {
    /** Called on finger-up with what the key press asks for. */
    var onAction: (Action) -> Unit = {}

    /** Called with the shown text of a tapped suggestion. */
    var onSuggestion: (String) -> Unit = {}
    private var suggestions: List<String> = emptyList()
    private var barSlots = 0
    private var downSlot = -1

    /** Completions in their normal case; the case toggle is applied when they are drawn and tapped. */
    fun setSuggestions(list: List<String>) {
        if (list == suggestions) return
        suggestions = list
        invalidate()
    }

    private val audio = context.getSystemService(android.media.AudioManager::class.java)

    /** Android's standard key click; it stays silent when the phone's touch sounds are off. */
    private fun click(action: Action? = null) {
        val fx = when (action) {
            Action.Space, Action.Backspace, Action.DeleteWord, Action.DeleteAll -> android.media.AudioManager.FX_KEYPRESS_SPACEBAR
            Action.Enter -> android.media.AudioManager.FX_KEYPRESS_RETURN
            else -> android.media.AudioManager.FX_KEYPRESS_STANDARD
        }
        val pct = prefs.clickVolumePct
        if (pct <= 0) return
        audio?.playSoundEffect(fx, if (pct >= 100) -1f else pct / 100f)
    }

    private fun shownSuggestion(i: Int) = suggestions[i].let { if (upper) it.uppercase() else it }

    /** How many of the suggestions fit side by side in equal slots, 5 at most. */
    private fun fitSlots(): Int {
        if (pad.id != PadId.LETTER || suggestions.isEmpty() || width == 0) return 0
        barText.textSize = barHeight * 0.5f
        for (n in suggestions.size downTo 2) {
            val slot = width / n
            if ((0 until n).all { barText.measureText(shownSuggestion(it)) + barHeight * 0.4f <= slot }) return n
        }
        return 1
    }

    private var downX = 0f
    private var downY = 0f
    private var downRow = -1
    private var downCol = -1

    private val dm = resources.displayMetrics
    private val prefs = Prefs(context)
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> applySettings() }
    private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, dm)
    private fun sp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, dm)

    private var pad: Pad = Pads.letter
    private val caseState = CaseState()
    private val upper get() = caseState.upper

    /** With the "Show the finger's path" setting on, the path is drawn faint and fades out [TRAIL_MS] after the finger lifts. */
    private val trail = ArrayList<Float>()
    private var trailEndedAt = 0L
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val trailPath = android.graphics.Path()

    /** Back to the starting pad (letters, or numbers for number fields) with lower case, for a new text field. */
    fun reset(start: PadId = PadId.LETTER) { pad = Pads.get(start); caseState.reset(); suggestions = emptyList(); invalidate() }
    private var ink = KeyColors.FOREGROUND_DEFAULT

    private val background = Paint().apply { color = Color.rgb(222, 215, 202) }
    private val barPaint = Paint().apply { color = Color.rgb(244, 240, 232) }
    private val keyFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 250, 246) }
    private val functionFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(236, 229, 216) }
    private val keyBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(110, 102, 90); style = Paint.Style.STROKE; strokeWidth = dp(1.5f)
    }
    private val mainText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textAlign = Paint.Align.CENTER }
    private val edgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(70, 66, 60); }
    private val barText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(60, 54, 46); textAlign = Paint.Align.CENTER }
    private val barDivider = Paint().apply { color = Color.rgb(200, 192, 180) }

    private val drawables = HashMap<Pair<IconId, Boolean>, Drawable>()
    private fun icon(id: IconId, bold: Boolean): Drawable = drawables.getOrPut(id to bold) {
        val res = if (bold) when (id) {
            IconId.BACKSPACE -> R.drawable.ic_key_backspace_bold
            IconId.DELETE_WORD -> R.drawable.ic_key_delete_word_bold
            IconId.DELETE_ALL -> R.drawable.ic_key_delete_all_bold
            IconId.ENTER -> R.drawable.ic_key_enter_bold
            IconId.SPACE -> R.drawable.ic_key_space_bold
            IconId.CURSOR -> R.drawable.ic_key_cursor_bold
            IconId.UNDO -> R.drawable.ic_key_undo_bold
            IconId.CASE -> R.drawable.ic_key_case_bold
            IconId.EXTRA_PAD -> R.drawable.ic_key_extra_pad_bold
            IconId.SETTINGS -> R.drawable.ic_key_settings_bold
            IconId.ABC -> R.drawable.ic_key_abc_bold
            IconId.NUMBERS -> R.drawable.ic_key_numbers_bold
        } else when (id) {
            IconId.BACKSPACE -> R.drawable.ic_key_backspace
            IconId.DELETE_WORD -> R.drawable.ic_key_delete_word
            IconId.DELETE_ALL -> R.drawable.ic_key_delete_all
            IconId.ENTER -> R.drawable.ic_key_enter
            IconId.SPACE -> R.drawable.ic_key_space
            IconId.CURSOR -> R.drawable.ic_key_cursor
            IconId.UNDO -> R.drawable.ic_key_undo
            IconId.CASE -> R.drawable.ic_key_case
            IconId.EXTRA_PAD -> R.drawable.ic_key_extra_pad
            IconId.SETTINGS -> R.drawable.ic_key_settings
            IconId.ABC -> R.drawable.ic_key_abc
            IconId.NUMBERS -> R.drawable.ic_key_numbers
        }
        context.getDrawable(res)!!.mutate().also { it.setTint(ink) }
    }

    private var barHeight = 0f
    private var cellHeight = 0f

    /**
     * The empty row under the keys (the "Bottom gap" setting). It is painted with the keyboard background and has no keys;
     * it only keeps the keys clear of the gesture bar or navigation buttons that Android draws over the bottom of the
     * keyboard. A touch that starts in it acts as the space key does.
     */
    private var gapHeight = 0f
    private var downInGap = false

    init {
        applySettings()
    }

    /** Reads the saved settings: key and bar heights (share of screen height), character sizes, bold, colours. */
    private fun applySettings() {
        caseState.autoLower = prefs.autoLower
        val bg = prefs.colorBackground
        val fg = prefs.colorForeground
        val line = prefs.colorLine
        ink = fg
        background.color = bg
        barPaint.color = bg
        keyFill.color = prefs.colorKey
        functionFill.color = prefs.colorFunction
        keyBorder.color = line
        barDivider.color = KeyColors.barDivider(line, bg)
        mainText.color = fg
        edgeText.color = KeyColors.edgeText(fg, prefs.colorKey)
        barText.color = fg
        drawables.values.forEach { it.setTint(fg) }
        barHeight = dm.heightPixels * prefs.barPercent / 100f
        cellHeight = dm.heightPixels * prefs.cellPercent / 100f
        gapHeight = dm.heightPixels * prefs.gapPercent / 100f
        mainText.textSize = sp(prefs.mainSp.toFloat())
        edgeText.textSize = sp(prefs.edgeSp.toFloat())
        mainText.typeface = if (prefs.boldMain) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        edgeText.typeface = if (prefs.boldEdge) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        drawables.clear()
        requestLayout()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        prefs.listen(prefListener)
        applySettings()
    }

    override fun onDetachedFromWindow() {
        prefs.unlisten(prefListener)
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), (barHeight + 3 * cellHeight + gapHeight).toInt())
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        // The whole keyboard, bottom gap row included, is painted with the keyboard background, so nothing shows through.
        c.drawRect(0f, 0f, w, height.toFloat(), background)

        // Suggestion bar: empty until two letters are typed, and on the other pads (its space stays reserved).
        c.drawRect(0f, 0f, w, barHeight, barPaint)
        barText.textSize = barHeight * 0.5f
        barSlots = fitSlots()
        for (i in 0 until barSlots) {
            val slot = w / barSlots
            if (i > 0) c.drawRect(i * slot - 1f, barHeight * 0.2f, i * slot, barHeight * 0.8f, barDivider)
            c.drawText(shownSuggestion(i), (i + 0.5f) * slot, barHeight / 2f - (barText.ascent() + barText.descent()) / 2f, barText)
        }

        val cw = w / 4f
        val gap = dp(2f)
        val rect = RectF()
        for ((r, row) in pad.rows.withIndex()) {
            for ((col, key) in row.withIndex()) {
                rect.set(col * cw + gap, barHeight + r * cellHeight + gap, (col + 1) * cw - gap, barHeight + (r + 1) * cellHeight - gap)
                val radius = dp(6f)
                c.drawRoundRect(rect, radius, radius, if (col == 3) functionFill else keyFill)
                c.drawRoundRect(rect, radius, radius, keyBorder)
                drawKey(c, key, rect)
            }
        }
        drawTrail(c)
    }

    private fun drawTrail(c: Canvas) {
        if (!prefs.showTrail || trail.size < 4) return
        val age = if (trailEndedAt == 0L) 0L else android.os.SystemClock.uptimeMillis() - trailEndedAt
        if (age >= TRAIL_MS) { trail.clear(); return }
        trailPaint.color = ink
        trailPaint.alpha = (150 * (1f - age / TRAIL_MS.toFloat())).toInt()
        trailPaint.strokeWidth = dp(4f)
        trailPath.rewind()
        trailPath.moveTo(trail[0], trail[1])
        for (n in 2 until trail.size step 2) trailPath.lineTo(trail[n], trail[n + 1])
        c.drawPath(trailPath, trailPaint)
        c.drawCircle(trail[0], trail[1], dp(4f), trailPaint.also { it.style = Paint.Style.FILL })
        trailPaint.style = Paint.Style.STROKE
        if (trailEndedAt != 0L) postInvalidateOnAnimation()
    }

    private fun drawKey(c: Canvas, key: Key, r: RectF) {
        val inset = dp(7f)
        key.center?.let { drawCenter(c, it, r) }
        key.tl?.let { drawCorner(c, it, r.left + inset, r.top + inset, left = true, top = true) }
        key.tr?.let { drawCorner(c, it, r.right - inset, r.top + inset, left = false, top = true) }
        key.bl?.let { drawCorner(c, it, r.left + inset, r.bottom - inset, left = true, top = false) }
        key.br?.let { drawCorner(c, it, r.right - inset, r.bottom - inset, left = false, top = false) }
    }

    private fun drawCenter(c: Canvas, label: Label, r: RectF) {
        when (label) {
            is Label.Text -> c.drawText(CaseToggle.display(label.text, upper), r.centerX(), r.centerY() - (mainText.ascent() + mainText.descent()) / 2f, mainText)
            is Label.Icon -> drawIcon(c, label.id, r.centerX(), r.centerY(), mainText.textSize * 0.9f, prefs.boldMain)
        }
    }

    /** (x, y) is the corner point of the label's box: its outer corner, already moved in by the inset. */
    private fun drawCorner(c: Canvas, label: Label, x: Float, y: Float, left: Boolean, top: Boolean) {
        when (label) {
            is Label.Text -> {
                edgeText.textAlign = if (left) Paint.Align.LEFT else Paint.Align.RIGHT
                val baseline = if (top) y - edgeText.ascent() else y - edgeText.descent()
                c.drawText(CaseToggle.display(label.text, upper), x, baseline, edgeText)
            }
            is Label.Icon -> {
                val box = edgeText.textSize * 0.9f
                drawIcon(c, label.id, if (left) x + box / 2 else x - box / 2, if (top) y + box / 2 else y - box / 2, box, prefs.boldEdge)
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x; downY = e.y
                trail.clear(); trailEndedAt = 0L
                if (prefs.showTrail) { trail.add(e.x); trail.add(e.y) }
                downSlot = -1
                if (e.y < barHeight) {
                    if (barSlots > 0) downSlot = (e.x / (width / barSlots)).toInt().coerceIn(0, barSlots - 1)
                    downRow = -1
                    return downSlot >= 0
                }
                downInGap = false
                if (e.y >= barHeight + 3 * cellHeight) {
                    // The bottom gap row: a stray touch here is a space, like the space key.
                    downInGap = gapHeight > 0f
                    downRow = -1
                    return downInGap
                }
                downRow = ((e.y - barHeight) / cellHeight).toInt().takeIf { e.y >= barHeight && it in 0..2 } ?: -1
                downCol = (e.x / (width / 4f)).toInt().coerceIn(0, 3)
                return downRow >= 0
            }
            MotionEvent.ACTION_UP -> {
                if (prefs.showTrail && trail.isNotEmpty()) { trail.add(e.x); trail.add(e.y); trailEndedAt = android.os.SystemClock.uptimeMillis(); invalidate() }
                if (downSlot >= 0) {
                    val slot = (e.x / (width / barSlots)).toInt().coerceIn(0, barSlots - 1)
                    if (e.y < barHeight && slot == downSlot) { click(); val shown = shownSuggestion(slot); caseState.typed(true); onSuggestion(shown); invalidate() }
                    downSlot = -1
                    return true
                }
                if (downInGap) {
                    downInGap = false
                    click(Action.Space)
                    onAction(CaseToggle.apply(Action.Space, upper))
                    caseState.typed(false)
                    return true
                }
                if (downRow < 0) return true
                // The key where the touch started decides, even if the finger ends elsewhere.
                val corner = if (prefs.looseSwipes) {
                    Swipe.cornerLoose(e.x - downX, e.y - downY, width / 4f, minLength = prefs.swipeLengthPct / 100f)
                } else Swipe.corner(
                    e.x - downX, e.y - downY, width / 4f,
                    minSideways = prefs.swipeLengthPct / 100f,
                    minSlope = Swipe.slopeForAngle(prefs.swipeAngleDeg.toFloat()),
                )
                Log.d("ClayBird", "up dx=${(e.x - downX).toInt()} dy=${(e.y - downY).toInt()} key=$downRow,$downCol corner=$corner")
                val action = pad.action(downRow, downCol, corner)
                if (action != Action.OpenSettings) click(action)
                when (action) {
                    is Action.SwitchPad -> { pad = Pads.get(action.pad); caseState.typed(false); invalidate() }
                    Action.ToggleCase -> { caseState.toggle(); invalidate() }
                    else -> {
                        val typed = CaseToggle.apply(action, upper)
                        val letter = typed is Action.Insert && typed.text.length == 1 && typed.text[0].isLetter()
                        onAction(typed)
                        if (caseState.typed(letter)) invalidate()
                    }
                }
                downRow = -1
                return true
            }
            MotionEvent.ACTION_CANCEL -> { downRow = -1; downSlot = -1; downInGap = false; return true }
        }
        if (e.actionMasked == MotionEvent.ACTION_MOVE && prefs.showTrail && trail.isNotEmpty() && (downRow >= 0 || downInGap)) {
            for (h in 0 until e.historySize) { trail.add(e.getHistoricalX(h)); trail.add(e.getHistoricalY(h)) }
            trail.add(e.x); trail.add(e.y)
            invalidate()
        }
        return downRow >= 0 || downInGap
    }

    private fun drawIcon(c: Canvas, id: IconId, cx: Float, cy: Float, box: Float, bold: Boolean) {
        val d = icon(id, bold)
        val h = (box / 2).toInt()
        d.setBounds((cx - h).toInt(), (cy - h).toInt(), (cx + h).toInt(), (cy + h).toInt())
        d.draw(c)
    }
}
