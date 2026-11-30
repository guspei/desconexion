package ai.askpancho.desconexion

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.TextView

const val WHITE = 0xFFE6E6E6.toInt()
const val SOFT = 0xFFB0B0B0.toInt()
const val GRAY = 0xFF7A7A7A.toInt()
const val DIM = 0xFF3C3C3C.toInt()
const val WARN = 0xFFB35C5C.toInt()

val LIGHT: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)

fun Context.dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()

fun Context.label(s: CharSequence, sp: Float, color: Int) = TextView(this).apply {
    text = s
    textSize = sp
    typeface = LIGHT
    setTextColor(color)
}

fun ripple() = RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), null, ColorDrawable(Color.WHITE))

fun <V : View> V.tap(f: (V) -> Unit): V = apply {
    background = ripple()
    setOnClickListener { f(this) }
}

/** Text in a thin rounded frame, for what to tap next. */
fun Context.button(s: String, sp: Float = 20f) = label(s, sp, WHITE).apply {
    setPadding(dp(22), dp(10), dp(22), dp(10))
    val r = dp(24).toFloat()
    background = RippleDrawable(
        ColorStateList.valueOf(0x22FFFFFF),
        GradientDrawable().apply { cornerRadius = r; setStroke(dp(1), GRAY) },
        GradientDrawable().apply { cornerRadius = r; setColor(Color.WHITE) },
    )
}

fun Context.column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

/** Digits 1–9, then 0 and ⌫ ('<'). */
fun Context.keypad(press: (Char) -> Unit) = column().apply {
    for (line in listOf("123", "456", "789", " 0<")) {
        val r = LinearLayout(context)
        for (k in line) {
            val key = label(if (k == '<') "⌫" else k.toString(), 28f, WHITE).apply { gravity = Gravity.CENTER }
            if (k != ' ') key.tap {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                press(k)
            }
            r.addView(key, LinearLayout.LayoutParams(0, dp(68), 1f))
        }
        addView(r, LinearLayout.LayoutParams(-1, -2))
    }
}

/** A wrong answer struck through in red, then the right one. */
fun miss(typed: CharSequence, answer: String): CharSequence = SpannableStringBuilder(typed).apply {
    setSpan(StrikethroughSpan(), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    setSpan(ForegroundColorSpan(WARN), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    append("  ").append(answer)
}

/** The streak with a flame, top right of the sum screens. */
fun Context.streakLabel() = label(Store.streak.toString(), 20f, GRAY).apply {
    val s = dp(20)
    setCompoundDrawables(getDrawable(R.drawable.ic_flame)!!.mutate().apply { setTint(GRAY); setBounds(0, 0, s, s) }, null, null, null)
    compoundDrawablePadding = dp(6)
    gravity = Gravity.CENTER_VERTICAL
}

/** How long the streak stays big after an answer. */
const val POP_MS = 2000L

/** A title on the left and the streak on the right. */
fun Context.top(title: View, streak: View) = LinearLayout(this).apply {
    gravity = Gravity.CENTER_VERTICAL
    addView(title, LinearLayout.LayoutParams(0, -2, 1f))
    addView(streak)
}

/** How long a miss stays on screen, long enough to read the right answer. */
const val MISS_MS = 1800L

/** A row with a label on the left and a quieter value on the right. */
fun Context.row(name: String, value: String, nameColor: Int = WHITE, onTap: (LinearLayout) -> Unit): LinearLayout =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(12), 0, dp(12))
        addView(label(name, 22f, nameColor), LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(value, 18f, GRAY))
        tap(onTap)
    }

fun LinearLayout.setRow(name: String, value: String, nameColor: Int) {
    (getChildAt(0) as TextView).apply { text = name; setTextColor(nameColor) }
    (getChildAt(1) as TextView).text = value
}

/** Black, edge to edge, padded clear of the system bars and the keyboard. */
fun Activity.screen(root: View, side: Int = 32, vertical: Int = 28) {
    if (Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false)
    else @Suppress("DEPRECATION") {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }
    root.setBackgroundColor(Color.BLACK)
    root.setOnApplyWindowInsetsListener { v, ins ->
        val l: Int; val t: Int; val r: Int; val b: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val bars = ins.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val ime = ins.getInsets(WindowInsets.Type.ime())
            l = bars.left; t = bars.top; r = bars.right; b = maxOf(bars.bottom, ime.bottom)
        } else @Suppress("DEPRECATION") {
            l = ins.systemWindowInsetLeft; t = ins.systemWindowInsetTop
            r = ins.systemWindowInsetRight; b = ins.systemWindowInsetBottom
        }
        v.setPadding(dp(side) + l, dp(vertical) + t, dp(side) + r, dp(vertical) + b)
        ins
    }
    setContentView(root)
}
