package com.sqp.claybird

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import com.sqp.claybird.engine.ColorMath
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

/**
 * A small colour picker: a wheel for hue (around) and saturation (outward), a brightness bar, and a hex field.
 * [onChange] is called with each new colour while the finger moves or a valid hex value is typed.
 */
class ColorPickerView(context: Context, start: Int, private val onChange: (Int) -> Unit) : LinearLayout(context) {
    private val hsv = FloatArray(3).also { Color.colorToHSV(start, it) }
    private val hexField: EditText
    private val wheel: WheelView
    private val bar: BarView
    private var editing = false

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val d = resources.displayMetrics.density
        wheel = WheelView(context)
        bar = BarView(context)
        hexField = EditText(context).apply {
            setText(ColorMath.toHex(current()))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            gravity = Gravity.CENTER
            textSize = 18f
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (editing) return
                    val c = ColorMath.parseHex(s.toString()) ?: return
                    Color.colorToHSV(c, hsv)
                    wheel.invalidate(); bar.invalidate()
                    onChange(c)
                }
            })
        }
        addView(wheel, LayoutParams((240 * d).toInt(), (240 * d).toInt()))
        addView(bar, LayoutParams((240 * d).toInt(), (40 * d).toInt()).apply { topMargin = (12 * d).toInt() })
        addView(hexField, LayoutParams((140 * d).toInt(), LayoutParams.WRAP_CONTENT).apply { topMargin = (8 * d).toInt() })
    }

    private fun current() = Color.HSVToColor(hsv)

    /** The finger moved on the wheel or bar: update the hex field and tell the listener. */
    private fun changed() {
        val c = current()
        editing = true
        hexField.setText(ColorMath.toHex(c))
        hexField.setSelection(hexField.text.length)
        editing = false
        wheel.invalidate(); bar.invalidate()
        onChange(c)
    }

    private inner class WheelView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val dim = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f * resources.displayMetrics.density }

        override fun onDraw(c: Canvas) {
            val cx = width / 2f; val cy = height / 2f; val r = min(cx, cy) - ring.strokeWidth
            val hues = IntArray(7) { Color.HSVToColor(floatArrayOf(it * 60f, 1f, 1f)) }
            paint.shader = SweepGradient(cx, cy, hues, null)
            c.drawCircle(cx, cy, r, paint)
            paint.shader = RadialGradient(cx, cy, r, Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, paint)
            paint.shader = null
            dim.color = Color.argb(((1f - hsv[2]) * 255).toInt(), 0, 0, 0)
            c.drawCircle(cx, cy, r, dim)
            val a = Math.toRadians(hsv[0].toDouble())
            val x = cx + (hsv[1] * r * Math.cos(a)).toFloat()
            val y = cy + (hsv[1] * r * Math.sin(a)).toFloat()
            ring.color = Color.WHITE; c.drawCircle(x, y, 10f * resources.displayMetrics.density, ring)
            ring.color = Color.BLACK; c.drawCircle(x, y, 13f * resources.displayMetrics.density, ring)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) parent.requestDisallowInterceptTouchEvent(true)
            val cx = width / 2f; val cy = height / 2f; val r = min(cx, cy) - ring.strokeWidth
            val dx = e.x - cx; val dy = e.y - cy
            var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
            if (deg < 0) deg += 360f
            hsv[0] = deg
            hsv[1] = (hypot(dx, dy) / r).coerceIn(0f, 1f)
            changed()
            return true
        }
    }

    private inner class BarView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val knob = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f * resources.displayMetrics.density }
        private val rect = RectF()

        override fun onDraw(c: Canvas) {
            val pad = 12f * resources.displayMetrics.density
            rect.set(pad, height * 0.25f, width - pad, height * 0.75f)
            val full = Color.HSVToColor(floatArrayOf(hsv[0], hsv[1], 1f))
            paint.shader = LinearGradient(rect.left, 0f, rect.right, 0f, Color.BLACK, full, Shader.TileMode.CLAMP)
            c.drawRoundRect(rect, 8f, 8f, paint)
            val x = rect.left + hsv[2] * rect.width()
            knob.color = Color.WHITE; c.drawCircle(x, height / 2f, height * 0.4f, knob)
            knob.color = Color.BLACK; c.drawCircle(x, height / 2f, height * 0.4f + knob.strokeWidth, knob)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) parent.requestDisallowInterceptTouchEvent(true)
            val pad = 12f * resources.displayMetrics.density
            hsv[2] = ((e.x - pad) / (width - 2 * pad)).coerceIn(0f, 1f)
            changed()
            return true
        }
    }
}
