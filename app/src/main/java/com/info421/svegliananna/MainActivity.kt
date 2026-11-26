package com.info421.svegliananna

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val h = Handler(Looper.getMainLooper())
    private lateinit var big: TextView
    private lateinit var at: TextView
    private lateinit var left: TextView
    private lateinit var warn: TextView
    private var openedAt = 0L
    private var warnAction: (() -> Unit)? = null

    private val tick = object : Runnable {
        override fun run() {
            refresh()
            h.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = Ui.column(this)
        root.addView(Ui.text(this, "Sveglia Mamma", 18f, Ui.MUTED), Ui.lp(this, -1))
        big = Ui.text(this, "", 46f, Ui.TEXT, bold = true)
        root.addView(big, Ui.lp(this, -1, topDp = 8))
        at = Ui.text(this, "", 24f, Ui.TEXT)
        root.addView(at, Ui.lp(this, -1, topDp = 4))
        left = Ui.text(this, "", 22f, Ui.ACCENT, bold = true)
        root.addView(left, Ui.lp(this, -1, topDp = 4))

        warn = Ui.text(this, "", 16f, Ui.ACCENT).apply {
            visibility = View.GONE
            setOnClickListener { warnAction?.invoke() }
        }
        root.addView(warn, Ui.lp(this, -1, topDp = 8))

        root.addView(Ui.button(this, "+10 MIN", 54f, Ui.BLUE) { plus() }, Ui.lp(this, 0, weight = 1f, topDp = 16))
        root.addView(Ui.button(this, "−10 min", 28f, Ui.GREY) { minus() }, Ui.lp(this, 90, topDp = 14))
        root.addView(Ui.button(this, "FINE SVEGLIA\nazzera tutto", 28f, Ui.RED) { resetAll() }, Ui.lp(this, 120, topDp = 14))

        setContentView(root)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        // sveglia vecchia già passata e non in corso: pulisci
        if (Sveglia.count(this) > 0 && !Sveglia.isRinging(this) &&
            Sveglia.alarmAt(this) < System.currentTimeMillis() - 60_000
        ) {
            Sveglia.reset(this)
        }
        if (Sveglia.count(this) == 0) openedAt = System.currentTimeMillis()
        checkWarnings()
        h.post(tick)
    }

    override fun onPause() {
        super.onPause()
        h.removeCallbacks(tick)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        checkWarnings()
    }

    private fun plus() {
        if (Sveglia.isRinging(this)) {
            Sveglia.reset(this)
            openedAt = System.currentTimeMillis()
        }
        var n = Sveglia.count(this)
        val base = if (n == 0) openedAt else Sveglia.base(this)
        n++
        if (!Sveglia.program(this, base, n)) {
            Toast.makeText(this, "Serve il permesso 'Sveglie e promemoria'", Toast.LENGTH_LONG).show()
            openExactAlarmSettings()
            return
        }
        refresh()
    }

    private fun minus() {
        val n = Sveglia.count(this)
        if (n == 0) return
        if (n == 1) {
            resetAll()
            return
        }
        val base = Sveglia.base(this)
        if (base + (n - 1) * Sveglia.STEP_MS <= System.currentTimeMillis() + 30_000) {
            resetAll()
            return
        }
        Sveglia.program(this, base, n - 1)
        refresh()
    }

    private fun resetAll() {
        val had = Sveglia.count(this) > 0
        Sveglia.reset(this)
        openedAt = System.currentTimeMillis()
        refresh()
        if (had) Toast.makeText(this, "Sveglia azzerata", Toast.LENGTH_SHORT).show()
    }

    private fun refresh() {
        val n = Sveglia.count(this)
        if (Sveglia.isRinging(this)) {
            big.text = "Sta suonando!"
            at.text = "Premi FINE SVEGLIA"
            left.text = ""
            return
        }
        if (n == 0) {
            big.text = "Nessuna sveglia"
            at.text = "Ogni tocco su +10 = 10 minuti"
            left.text = ""
            return
        }
        val alarm = Sveglia.alarmAt(this)
        big.text = Ui.duration(n * Sveglia.STEP_MIN)
        at.text = "Suona alle " + Ui.hhmm(alarm)
        left.text = "Mancano " + Ui.countdown(alarm - System.currentTimeMillis())
    }

    private fun checkWarnings() {
        var msg: String? = null
        var action: (() -> Unit)? = null
        val nm = getSystemService(NotificationManager::class.java)

        if (!Sveglia.canScheduleExact(this)) {
            msg = "⚠ Attiva 'Sveglie e promemoria' — tocca qui"
            action = { openExactAlarmSettings() }
        } else if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            msg = "⚠ Notifiche disattivate: la sveglia non comparirebbe — tocca qui"
            action = {
                safeStart(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                )
            }
        } else if (Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()) {
            msg = "⚠ Consenti le notifiche a schermo intero — tocca qui"
            action = {
                safeStart(
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName"))
                )
            }
        }

        warnAction = action
        warn.text = msg ?: ""
        warn.visibility = if (msg == null) View.GONE else View.VISIBLE
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= 31) {
            safeStart(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
        }
    }

    private fun safeStart(i: Intent) {
        try {
            startActivity(i)
        } catch (e: Exception) {
            safeStartAppDetails()
        }
    }

    private fun safeStartAppDetails() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        } catch (e: Exception) { }
    }
}
