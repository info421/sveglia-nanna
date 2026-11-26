package com.info421.svegliananna

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator

/** Servizio che fa suonare e vibrare la sveglia finché non la fermi. */
class AlarmService : Service() {

    companion object {
        const val NOTIF_ID = 42
        const val CHANNEL = "sveglia_suona"
        private const val MAX_RING_MS = 30 * 60_000L // si spegne da sola dopo 30 minuti
    }

    private var player: MediaPlayer? = null
    private var vib: Vibrator? = null
    private val h = Handler(Looper.getMainLooper())
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        startForeground(NOTIF_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        if (!started) {
            started = true
            startRinging()
            h.postDelayed({ Sveglia.reset(this) }, MAX_RING_MS)
        }
        return START_NOT_STICKY
    }

    private fun createChannel() {
        val ch = NotificationChannel(CHANNEL, "Sveglia che suona", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun buildNotification(): Notification {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val full = PendingIntent.getActivity(
            this, 2,
            Intent(this, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            flags
        )
        val stop = PendingIntent.getBroadcast(
            this, 3, Intent(this, AlarmReceiver::class.java).setAction(Sveglia.ACTION_STOP), flags
        )
        val snooze = PendingIntent.getBroadcast(
            this, 4, Intent(this, AlarmReceiver::class.java).setAction(Sveglia.ACTION_SNOOZE), flags
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_sveglia)
            .setContentTitle("Sveglia!")
            .setContentText("Tocca FINE SVEGLIA per fermarla")
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .addAction(Notification.Action.Builder(null as Icon?, "FINE SVEGLIA", stop).build())
            .addAction(Notification.Action.Builder(null as Icon?, "ANCORA 10 MIN", snooze).build())
            .build()
    }

    private fun startRinging() {
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // Se il volume sveglia è a zero lo porta a metà, altrimenti non suonerebbe
        try {
            val am = getSystemService(AudioManager::class.java)
            if (am.getStreamVolume(AudioManager.STREAM_ALARM) == 0) {
                am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM) / 2, 0)
            }
        } catch (e: Exception) { }

        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            player = MediaPlayer().apply {
                setWakeMode(this@AlarmService, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(alarmAttrs)
                setDataSource(this@AlarmService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            player?.release()
            player = null
        }

        try {
            vib = getSystemService(Vibrator::class.java)
            @Suppress("DEPRECATION")
            vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 700), 0), alarmAttrs)
        } catch (e: Exception) { }
    }

    override fun onDestroy() {
        h.removeCallbacksAndMessages(null)
        try {
            player?.stop()
        } catch (e: Exception) { }
        player?.release()
        player = null
        vib?.cancel()
        Sveglia.setRinging(this, false)
        super.onDestroy()
    }
}
