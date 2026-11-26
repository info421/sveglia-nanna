package com.info421.svegliananna

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/** Stato e programmazione dell'unica sveglia temporanea dell'app. */
object Sveglia {
    const val STEP_MIN = 10
    const val STEP_MS = STEP_MIN * 60_000L
    const val ACTION_FIRE = "com.info421.svegliananna.FIRE"
    const val ACTION_STOP = "com.info421.svegliananna.STOP"
    const val ACTION_SNOOZE = "com.info421.svegliananna.SNOOZE"

    private fun prefs(c: Context) = c.getSharedPreferences("sveglia", Context.MODE_PRIVATE)

    fun base(c: Context): Long = prefs(c).getLong("base", 0L)
    fun count(c: Context): Int = prefs(c).getInt("count", 0)
    fun alarmAt(c: Context): Long {
        val n = count(c)
        return if (n == 0) 0L else base(c) + n * STEP_MS
    }

    fun isRinging(c: Context): Boolean = prefs(c).getBoolean("ringing", false)
    fun setRinging(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("ringing", v).commit()
    }

    fun canScheduleExact(c: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun firePi(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 0,
        Intent(c, AlarmReceiver::class.java).setAction(ACTION_FIRE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Programma la sveglia a base + count*10min. Ritorna false se manca il permesso. */
    fun program(c: Context, base: Long, count: Int): Boolean {
        if (count <= 0) {
            reset(c)
            return true
        }
        val at = base + count * STEP_MS
        return try {
            val am = c.getSystemService(AlarmManager::class.java)
            val show = PendingIntent.getActivity(
                c, 1, Intent(c, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), firePi(c))
            prefs(c).edit().putLong("base", base).putInt("count", count).commit()
            true
        } catch (e: SecurityException) {
            false
        }
    }

    /** FINE SVEGLIA: ferma il suono e cancella tutto. */
    fun reset(c: Context) {
        c.getSystemService(AlarmManager::class.java).cancel(firePi(c))
        prefs(c).edit().clear().commit()
        c.stopService(Intent(c, AlarmService::class.java))
        c.getSystemService(NotificationManager::class.java).cancel(AlarmService.NOTIF_ID)
    }

    /** Rimanda di 10 minuti da adesso. */
    fun snooze(c: Context) {
        c.stopService(Intent(c, AlarmService::class.java))
        setRinging(c, false)
        program(c, System.currentTimeMillis(), 1)
    }
}
