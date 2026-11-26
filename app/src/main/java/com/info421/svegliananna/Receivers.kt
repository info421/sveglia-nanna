package com.info421.svegliananna

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.action) {
            Sveglia.ACTION_STOP -> Sveglia.reset(c)
            Sveglia.ACTION_SNOOZE -> Sveglia.snooze(c)
            else -> {
                if (Sveglia.count(c) == 0) return
                Sveglia.setRinging(c, true)
                c.startForegroundService(Intent(c, AlarmService::class.java))
            }
        }
    }
}

/** Dopo un riavvio o un aggiornamento rimette la sveglia, se ancora valida. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val n = Sveglia.count(c)
        if (n == 0) return
        if (Sveglia.alarmAt(c) > System.currentTimeMillis()) {
            Sveglia.program(c, Sveglia.base(c), n)
        } else {
            Sveglia.reset(c)
        }
    }
}
