package de.beamertimer

import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.os.Build
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class TimerService : Service() {

    private var timerThread: Thread? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        val duration = intent?.getIntExtra("duration", 3600) ?: 3600

        createNotification()

        val power = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = power.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "BeamerTimer:Timer"
        )
        wakeLock?.acquire((duration + 120L) * 1000L)

        timerThread?.interrupt()

        timerThread = thread {
            try {
                Thread.sleep(duration * 1000L)

                if (!Shizuku.pingBinder()) return@thread

                val method = Shizuku::class.java.getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java
                )

                method.isAccessible = true

                val process = method.invoke(
                    null,
                    arrayOf(
                        "sh",
                        "-c",
                        "input keyevent 26; sleep 60; input keyevent 66"
                    ),
                    null,
                    null
                ) as Process

                process.waitFor()

            } catch (_: InterruptedException) {
            } catch (_: Exception) {
            } finally {
                wakeLock?.let {
                    if (it.isHeld) it.release()
                }
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun createNotification() {
        val channelId = "beamer_timer"

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "Beamer Timer",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
        } else {
            Notification.Builder(this)
        }
            .setContentTitle("Beamer Timer läuft")
            .setContentText("Der Beamer wird nach Ablauf heruntergefahren.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .build()

        startForeground(1, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        timerThread?.interrupt()
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        super.onDestroy()
    }
}
