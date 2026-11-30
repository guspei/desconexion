package ai.askpancho.desconexion

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView

/** Ten sums against the clock, unlocking nothing. A miss shows the right answer and moves on. */
class PracticeActivity : Activity() {
    private companion object {
        const val COUNT = 10
    }

    private val h = Handler(Looper.getMainLooper())
    private val typed = StringBuilder()
    private var answer = ""
    private var done = 0
    private var right = 0
    private var started = 0L
    private var running = false
    private var busy = false

    private lateinit var clock: TextView
    private lateinit var count: TextView
    private lateinit var problem: TextView
    private lateinit var input: TextView
    private lateinit var again: TextView
    private lateinit var streak: TextView
    private lateinit var big: StreakPop
    private lateinit var pad: LinearLayout

    private val tick: Runnable = Runnable {
        val t = elapsed()
        clock.text = Fmt.clock(t)
        h.postDelayed(tick, 1000 - t % 1000)
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        clock = label("", 20f, GRAY)
        count = label("", 15f, GRAY).apply { setPadding(0, dp(4), 0, 0) }
        problem = label("", 36f, WHITE).apply { gravity = Gravity.CENTER }
        input = label("", 36f, WHITE).apply { gravity = Gravity.CENTER; minHeight = dp(64) }
        again = button("otra vez").apply { setOnClickListener { begin() } }
        pad = keypad(::press)
        streak = streakLabel()
        big = StreakPop(this)

        val col = column()
        col.addView(top(clock, streak))
        col.addView(count)
        col.addView(Space(this), LinearLayout.LayoutParams(-1, 0, 1f))
        col.addView(problem, LinearLayout.LayoutParams(-1, -2))
        col.addView(input, LinearLayout.LayoutParams(-1, -2))
        col.addView(big, LinearLayout.LayoutParams(-2, -2).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(16)
        })
        col.addView(again, LinearLayout.LayoutParams(-2, -2).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(24)
        })
        col.addView(Space(this), LinearLayout.LayoutParams(-1, 0, 1f))
        col.addView(pad, LinearLayout.LayoutParams(-1, -2))
        screen(col)
        begin()
    }

    override fun onResume() {
        super.onResume()
        if (running) tick.run()
    }

    override fun onPause() {
        h.removeCallbacks(tick)
        super.onPause()
    }

    override fun onDestroy() {
        h.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun elapsed() = SystemClock.elapsedRealtime() - started

    private fun begin() {
        done = 0
        right = 0
        running = true
        started = SystemClock.elapsedRealtime()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        problem.textSize = 36f
        input.setTextColor(WHITE)
        input.textSize = 36f
        again.visibility = View.GONE
        pad.visibility = View.VISIBLE
        h.removeCallbacks(tick)
        tick.run()
        next()
    }

    private fun next() {
        val (q, a) = Challenge.next()
        problem.text = q
        answer = a.toString()
        typed.clear()
        input.text = ""
        count.text = "${done + 1}/$COUNT"
    }

    private fun press(k: Char) {
        if (busy || !running) return
        if (k == '<') {
            if (typed.isNotEmpty()) typed.setLength(typed.length - 1)
        } else typed.append(k)
        input.text = typed
        if (typed.length < answer.length) return
        val ok = typed.toString() == answer
        val lost = Store.streak
        Store.scored(ok)
        streak.text = Store.streak.toString()
        big.show(lost, Store.streak)
        if (ok) {
            right++
            advance()
        } else {
            busy = true
            input.text = miss(typed, answer)
            h.postDelayed({ busy = false; advance() }, MISS_MS)
        }
    }

    private fun advance() {
        if (++done < COUNT) return next()
        val t = elapsed()
        running = false
        h.removeCallbacks(tick)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (right == COUNT && (Store.best == 0L || t < Store.best)) Store.best = t

        clock.text = ""
        count.text = ""
        problem.textSize = 56f
        problem.text = Fmt.clock(t)
        input.textSize = 20f
        input.setTextColor(GRAY)
        input.text = "$right/$COUNT" + if (Store.best > 0) "   mejor ${Fmt.clock(Store.best)}" else ""
        pad.visibility = View.INVISIBLE
        again.visibility = View.VISIBLE
    }
}
