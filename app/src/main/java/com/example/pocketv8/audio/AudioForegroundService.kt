package com.example.pocketv8.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import com.example.pocketv8.R

/**
 * Background media host — SKELETON (not started in this Demo).
 *
 * Today the [AudioEngine] is owned by MainViewModel, so audio plays only while the app
 * is in the foreground. To support background / lock-screen playback:
 *   1. Move AudioEngine ownership here — create the stream in onStartCommand.
 *   2. Call startForeground(NOTIF_ID, buildNotification()) within 5 s of start
 *      (Android 14+ requires the mediaPlayback foreground service type — declared).
 *   3. Have the UI bind to this service and forward preset / speed / throttle.
 * The manifest already declares this service with foregroundServiceType=mediaPlayback.
 */
class AudioForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // audioEngine.start()
        // startForeground(NOTIF_ID, buildNotification())
        return START_STICKY
    }

    @Suppress("unused") // used once background playback is wired in
    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW)
            )
        }
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notif_playing))
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
    }

    companion object {
        private const val NOTIF_ID = 0x7717
        private const val CHANNEL_ID = "pocketv8.media"
    }
}
