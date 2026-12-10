package com.sanvo.app.unlock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.sanvo.app.MainActivity
import com.sanvo.app.R
import com.sanvo.app.data.VocabEngine
import com.sanvo.app.widget.SanvoWidgetProvider
import com.sanvo.app.widget.VisualBadgeRenderer

class UnlockMonitorService : Service() {

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT) {
                val state = VocabEngine.loadState(context)
                val (synced, _) = VocabEngine.ensureDailyDeck(context, state)
                val advanced = synced.copy(manualOffset = synced.manualOffset + 1)
                VocabEngine.saveState(context, advanced)
                SanvoWidgetProvider.refreshAll(context)
                showVocabPopupNotification(context)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannels(this)
        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(unlockReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(unlockReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notif = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(FG_NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(FG_NOTIF_ID, notif)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(unlockReceiver) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildForegroundNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this,
            9001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_sanvo_launcher)
            .setContentTitle("Sanvo aktif saat buka kunci")
            .setContentText("Kosakata baru muncul tiap layar HP dibuka.")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(pending)
            .build()
    }

    companion object {
        private const val CHANNEL_SERVICE = "sanvo_unlock_service"
        private const val CHANNEL_POPUP = "sanvo_vocab_popup"
        private const val FG_NOTIF_ID = 7001
        private const val POPUP_NOTIF_ID = 7002

        fun start(context: Context) {
            val intent = Intent(context, UnlockMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, UnlockMonitorService::class.java))
        }

        fun ensureChannels(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val svcChannel = NotificationChannel(
                CHANNEL_SERVICE,
                "Sanvo Unlock Monitor",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Menjaga notifikasi kosakata otomatis saat buka kunci."
                setShowBadge(false)
            }
            val popChannel = NotificationChannel(
                CHANNEL_POPUP,
                "Kosakata Saat Buka HP",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Menampilkan kosakata baru tiap kali layar dibuka."
            }
            nm.createNotificationChannel(svcChannel)
            nm.createNotificationChannel(popChannel)
        }

        fun showVocabPopupNotification(context: Context) {
            ensureChannels(context)
            val state = VocabEngine.loadState(context)
            val (_, snap) = VocabEngine.snapshot(context, state)
            val e = snap.entry

            val title = buildString {
                append("[${snap.pairBadge}] ${e.word}")
                if (e.phonetic.isNotBlank()) append(" (/${e.phonetic}/)")
                append(" = ${e.meaning}")
            }
            val body = buildString {
                append(e.example)
                if (e.exampleReading.isNotBlank()) append("\n(${e.exampleReading})")
                if (e.exampleTranslation.isNotBlank()) append("\n\u21B3 ${e.exampleTranslation}")
            }

            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                8001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val knownIntent = Intent(context, SanvoWidgetProvider::class.java).apply {
                action = SanvoWidgetProvider.ACTION_MARK_KNOWN
                putExtra(SanvoWidgetProvider.EXTRA_CONCEPT_ID, e.conceptId)
            }
            val knownPending = PendingIntent.getBroadcast(
                context,
                8002,
                knownIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val nextIntent = Intent(context, SanvoWidgetProvider::class.java).apply {
                action = SanvoWidgetProvider.ACTION_NEXT_WORD
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                8003,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notif = NotificationCompat.Builder(context, CHANNEL_POPUP)
                .setSmallIcon(R.drawable.ic_sanvo_launcher)
                .setLargeIcon(VisualBadgeRenderer.renderBadge(e.visual, 128))
                .setContentTitle(title)
                .setContentText(e.exampleTranslation.ifBlank { e.example })
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(openPending)
                .addAction(0, "\u2713 Hafal", knownPending)
                .addAction(0, "\u2192 Next", nextPending)
                .build()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(POPUP_NOTIF_ID, notif)
        }
    }
}
