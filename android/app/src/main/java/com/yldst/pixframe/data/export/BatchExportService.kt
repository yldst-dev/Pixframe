package com.yldst.pixframe.data.export

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.yldst.pixframe.R

class BatchExportService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                val current = intent?.getIntExtra(EXTRA_CURRENT, 0) ?: 0
                val total = intent?.getIntExtra(EXTRA_TOTAL, 0) ?: 0
                val fileName = intent?.getStringExtra(EXTRA_FILE_NAME).orEmpty()
                ensureChannel()
                val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setContentTitle(getString(R.string.export_notification_title))
                    .setContentText(
                        if (total > 0) "$current / $total  $fileName".trim() else getString(R.string.export_preparing),
                    )
                    .setProgress(total.coerceAtLeast(1), current.coerceAtMost(total.coerceAtLeast(1)), total == 0)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setSilent(true)
                    .build()

                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            }
        }
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.export_notification_channel),
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "pixframe_batch_export"
        private const val NOTIFICATION_ID = 4102
        private const val ACTION_PROGRESS = "com.yldst.pixframe.action.EXPORT_PROGRESS"
        private const val ACTION_STOP = "com.yldst.pixframe.action.EXPORT_STOP"
        private const val EXTRA_CURRENT = "current"
        private const val EXTRA_TOTAL = "total"
        private const val EXTRA_FILE_NAME = "file_name"

        fun updateProgress(context: Context, current: Int, total: Int, fileName: String) {
            runCatching {
                val intent = Intent(context, BatchExportService::class.java).apply {
                    action = ACTION_PROGRESS
                    putExtra(EXTRA_CURRENT, current)
                    putExtra(EXTRA_TOTAL, total)
                    putExtra(EXTRA_FILE_NAME, fileName)
                }
                context.startForegroundService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, BatchExportService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            }
        }
    }
}
