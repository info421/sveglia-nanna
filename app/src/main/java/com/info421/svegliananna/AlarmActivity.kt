package com.info421.svegliananna

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.TextView

/** Schermata a tutto schermo che compare quando la sveglia suona. */
class AlarmActivity : Activity() {

    private val h = Handler(Looper.getMainLooper())
    private lateinit var clock: TextView

    private val check = object : Runnable {
        override fun run() {
            if (!Sveglia.isRinging(this@AlarmActivity)) {
                finish()
                return
            }
            clock.text = Ui.hhmm(System.currentTimeMillis())
            h.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = Ui.column(this)
        clock = Ui.text(this, Ui.hhmm(System.currentTimeMillis()), 80f, Ui.TEXT, bold = true)
        root.addView(clock, Ui.lp(this, -1, topDp = 24))
        root.addView(Ui.text(this, "Sveglia!", 30f, Ui.ACCENT, bold = true), Ui.lp(this, -1, topDp = 4))

        root.addView(Ui.button(this, "FINE SVEGLIA", 44f, Ui.RED) {
            Sveglia.reset(this)
            finish()
        }, Ui.lp(this, 0, weight = 1f, topDp = 28))

        root.addView(Ui.button(this, "Ancora 10 min", 28f, Ui.GREY) {
            Sveglia.snooze(this)
            finish()
        }, Ui.lp(this, 110, topDp = 16))

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        h.post(check)
    }

    override fun onPause() {
        super.onPause()
        h.removeCallbacks(check)
    }
}
