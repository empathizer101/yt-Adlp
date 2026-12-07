package com.empathizer101.ytadlp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.empathizer101.ytadlp.MainActivity
import com.empathizer101.ytadlp.R
import com.empathizer101.ytadlp.data.DownloadRepository
import com.empathizer101.ytadlp.model.AppSettings
import com.empathizer101.ytadlp.model.ExistingFileAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DownloadForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel(this)

        when (intent?.action) {
            ACTION_CANCEL -> {
                DownloadRepository.cancelActiveDownload()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val url = intent.getStringExtra(EXTRA_URL).orEmpty()
                val presetId = intent.getStringExtra(EXTRA_PRESET_ID).orEmpty()
                val playlistMode = intent.getBooleanExtra(EXTRA_PLAYLIST_MODE, false)
                val actionName = intent.getStringExtra(EXTRA_EXISTING_ACTION) ?: ExistingFileAction.DUPLICATE.name
                val existingAction = runCatching { ExistingFileAction.valueOf(actionName) }
                    .getOrDefault(ExistingFileAction.DUPLICATE)

                val notif = buildProgressNotification("Preparing download...", -1, ongoing = true)
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notif,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    } else {
                        0
                    },
                )

                acquireWakeLock()

                activeJob?.cancel()
                activeJob = serviceScope.launch {
                    val observer = launch {
                        DownloadRepository.state.collectLatest { snapshot ->
                            if (snapshot.isRunning) {
                                val pct = if (snapshot.progressPercent > 0f) snapshot.progressPercent.toInt() else -1
                                updateNotification(
                                    buildProgressNotification(snapshot.statusText, pct, ongoing = true),
                                )
                            }
                        }
                    }

                    try {
                        val settings = AppSettings.load(applicationContext)
                        DownloadRepository.runDownloadJob(
                            context = applicationContext,
                            url = url,
                            presetId = presetId,
                            playlistMode = playlistMode,
                            settings = settings,
                            existingFileAction = existingAction,
                        )
                    } finally {
                        observer.cancel()
                        val finalStatus = DownloadRepository.state.value.statusText
                        postCompletionNotification(finalStatus)
                        releaseWakeLock()
                        ServiceCompat.stopForeground(this@DownloadForegroundService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ytAdlp::DownloadWakeLock").apply {
            setReferenceCounted(false)
            acquire(2 * 60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
    }

    private fun buildProgressNotification(
        statusText: String,
        progressPercent: Int,
        ongoing: Boolean,
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val cancelIntent = Intent(this, DownloadForegroundService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPending = PendingIntent.getService(
            this,
            101,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.app_logo)
            .setContentTitle("yt-Adlp Download")
            .setContentText(statusText)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setContentIntent(openPending)
            .apply {
                if (progressPercent in 0..100) {
                    setProgress(100, progressPercent, false)
                } else {
                    setProgress(100, 0, true)
                }
                addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelPending)
            }
            .build()
    }

    private fun updateNotification(notification: Notification) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIFICATION_ID, notification)
    }

    private fun postCompletionNotification(status: String) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            102,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val doneNotif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.app_logo)
            .setContentTitle("yt-Adlp")
            .setContentText(status)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()
        nm.notify(COMPLETION_NOTIFICATION_ID, doneNotif)
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "yt_adlp_downloads"
        private const val NOTIFICATION_ID = 2001
        private const val COMPLETION_NOTIFICATION_ID = 2002
        const val ACTION_START = "com.empathizer101.ytadlp.action.START_DOWNLOAD"
        const val ACTION_CANCEL = "com.empathizer101.ytadlp.action.CANCEL_DOWNLOAD"
        const val EXTRA_URL = "extra_url"
        const val EXTRA_PRESET_ID = "extra_preset_id"
        const val EXTRA_PLAYLIST_MODE = "extra_playlist_mode"
        const val EXTRA_EXISTING_ACTION = "extra_existing_action"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Media Downloads",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Live progress and status for yt-Adlp downloads"
            }
            nm.createNotificationChannel(channel)
        }

        fun startDownload(
            context: Context,
            url: String,
            presetId: String,
            playlistMode: Boolean,
            existingFileAction: ExistingFileAction,
        ) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_PRESET_ID, presetId)
                putExtra(EXTRA_PLAYLIST_MODE, playlistMode)
                putExtra(EXTRA_EXISTING_ACTION, existingFileAction.name)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
