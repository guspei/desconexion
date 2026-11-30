package ai.askpancho.desconexion

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout

/**
 * The streak big for a moment after an answer. A hit rolls the next number up into place
 * and the flame jumps; a miss counts down to 0 in red and shakes.
 */
class StreakPop(c: Context) : LinearLayout(c) {
    private val h = Handler(Looper.getMainLooper())
    private val flame = ImageView(c).apply { setImageResource(R.drawable.ic_flame) }
    private val box = FrameLayout(c)
    private val now = digits()
    private val incoming = digits()
    private var shown = 0
    private var count: ValueAnimator? = null
    private var shake: ObjectAnimator? = null
    private val hide = Runnable {
        animate().alpha(0f).setDuration(300).withEndAction { visibility = View.INVISIBLE }
    }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        visibility = View.INVISIBLE
        clipChildren = false // the flame grows past its edges when it jumps
        val s = c.dp(48)
        addView(flame, LayoutParams(s, s).apply { marginEnd = c.dp(14) })
        box.addView(now, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        box.addView(incoming, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        addView(box)
    }

    private fun digits() = context.label("", 56f, WHITE).apply { fontFeatureSettings = "tnum" }

    fun show(from: Int, to: Int) {
        h.removeCallbacksAndMessages(null)
        animate().cancel()
        count?.cancel()
        shake?.cancel()
        flame.animate().cancel()
        alpha = 1f
        translationX = 0f
        flame.scaleX = 1f
        flame.scaleY = 1f
        val color = if (to > from) WHITE else WARN
        now.setTextColor(color)
        incoming.setTextColor(color)
        flame.setColorFilter(color)
        snap(from)
        visibility = View.VISIBLE

        if (to > from) h.postDelayed({
            roll(to, up = true, ms = 380)
            flame.animate().scaleX(1.4f).scaleY(1.4f).setDuration(160).setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    flame.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(OvershootInterpolator(4f))
                }
        }, 150)
        else h.postDelayed({ countDown(from) }, 150)
        h.postDelayed(hide, POP_MS - 300)
    }

    /** Shows [n] still, dropping any roll half way. */
    private fun snap(n: Int) {
        now.animate().cancel()
        incoming.animate().cancel()
        now.text = n.toString()
        now.translationY = 0f
        incoming.text = ""
        shown = n
    }

    /** The shown number slides out up (or down) as [n] slides in from below (or above). */
    private fun roll(n: Int, up: Boolean, ms: Long) {
        snap(shown)
        val d = (if (box.height > 0) box.height else now.lineHeight).toFloat() * if (up) 1 else -1
        incoming.text = n.toString()
        incoming.translationY = d
        shown = n
        val ease = if (up) OvershootInterpolator(1.6f) else DecelerateInterpolator()
        now.animate().translationY(-d).setDuration(ms).setInterpolator(ease)
        incoming.animate().translationY(0f).setDuration(ms).setInterpolator(ease).withEndAction { snap(n) }
    }

    /** One number at a time down to 0, quick at first and slower at the end. */
    private fun countDown(from: Int) {
        if (from == 0) return shakeIt()
        val total = (from * 140L).coerceIn(350L, 1000L)
        val step = (total / from).coerceIn(40L, 160L)
        count = ValueAnimator.ofInt(from, 0).apply {
            duration = total
            interpolator = DecelerateInterpolator(1.5f)
            addUpdateListener { val v = it.animatedValue as Int; if (v != shown) roll(v, up = false, ms = step) }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(a: Animator) { cancelled = true }
                override fun onAnimationEnd(a: Animator) { if (!cancelled) h.postDelayed({ shakeIt() }, step) }
            })
            start()
        }
    }

    private fun shakeIt() {
        val x = context.dp(10).toFloat()
        shake = ObjectAnimator.ofFloat(this, View.TRANSLATION_X, 0f, x, -x, x * .6f, -x * .6f, x * .3f, 0f)
            .apply { duration = 420; start() }
    }
}
