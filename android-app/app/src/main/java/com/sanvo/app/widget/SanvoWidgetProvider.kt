package com.sanvo.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.sanvo.app.MainActivity
import com.sanvo.app.R
import com.sanvo.app.data.VocabEngine
import com.sanvo.app.data.WidgetTheme
import java.util.concurrent.TimeUnit

class SanvoWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        schedulePeriodicRefresh(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        schedulePeriodicRefresh(context)
        for (id in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_MARK_KNOWN -> {
                val conceptId = intent.getStringExtra(EXTRA_CONCEPT_ID).orEmpty()
                val state = VocabEngine.loadState(context)
                val (synced, deck) = VocabEngine.ensureDailyDeck(context, state)
                val target = conceptId.ifBlank { deck.firstOrNull()?.conceptId.orEmpty() }
                if (target.isNotBlank()) {
                    val updated = VocabEngine.promoteWord(target, synced)
                    VocabEngine.saveState(context, updated)
                }
                refreshAll(context)
            }
            ACTION_NEXT_WORD -> {
                val state = VocabEngine.loadState(context)
                val (synced, _) = VocabEngine.ensureDailyDeck(context, state)
                val updated = synced.copy(manualOffset = synced.manualOffset + 1)
                VocabEngine.saveState(context, updated)
                refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_MARK_KNOWN = "com.sanvo.app.ACTION_MARK_KNOWN"
        const val ACTION_NEXT_WORD = "com.sanvo.app.ACTION_NEXT_WORD"
        const val EXTRA_CONCEPT_ID = "extra_concept_id"
        private const val WORK_NAME = "sanvo_widget_periodic_refresh"

        fun schedulePeriodicRefresh(context: Context) {
            val req = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SanvoWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        fun updateSingleWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val state = VocabEngine.loadState(context)
            val (syncedState, snap) = VocabEngine.snapshot(context, state)
            VocabEngine.saveState(context, syncedState)

            val views = RemoteViews(context.packageName, R.layout.widget_sanvo)
            val e = snap.entry
            val isLight = (snap.theme == WidgetTheme.STICKY)

            val bgRes = when (snap.theme) {
                WidgetTheme.TERMINAL -> R.drawable.bg_widget_terminal
                WidgetTheme.STICKY -> R.drawable.bg_widget_sticky
                WidgetTheme.GRADIENT -> R.drawable.bg_widget_gradient
                WidgetTheme.FLASHCARD -> R.drawable.bg_widget_flashcard
            }
            views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)

            val wordColor = if (isLight) Color.parseColor("#1F2937") else Color.WHITE
            val accentColor = when (snap.theme) {
                WidgetTheme.TERMINAL -> Color.parseColor("#4ADE80")
                WidgetTheme.STICKY -> Color.parseColor("#111827")
                WidgetTheme.GRADIENT -> Color.WHITE
                WidgetTheme.FLASHCARD -> Color.parseColor("#34D399")
            }
            val metaColor = if (isLight) Color.parseColor("#6B7280") else Color.parseColor("#9CA3AF")
            val exampleColor = if (isLight) Color.parseColor("#374151") else Color.parseColor("#E2E8F0")
            val trColor = if (isLight) Color.parseColor("#6B7280") else Color.parseColor("#94A3B8")
            val secPillBg = if (isLight) R.drawable.bg_pill_secondary_light else R.drawable.bg_pill_secondary
            val secPillText = if (isLight) Color.parseColor("#1F2937") else Color.parseColor("#F1F5F9")

            val streakSuffix = if (snap.streak > 0) " \u00B7 \uD83D\uDD25${snap.streak}" else ""
            views.setTextViewText(R.id.txt_pair, snap.pairBadge)
            views.setTextColor(R.id.txt_pair, accentColor)
            views.setTextViewText(R.id.txt_progress, "words ${snap.doneCount}/${snap.totalCount}$streakSuffix")
            views.setTextColor(R.id.txt_progress, metaColor)

            views.setViewVisibility(
                R.id.txt_dots,
                if (snap.theme == WidgetTheme.TERMINAL) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.txt_cmd,
                if (snap.theme == WidgetTheme.TERMINAL) View.VISIBLE else View.GONE
            )
            val cmdText = when {
                snap.allDone -> "~ % sanvo --done \u2713"
                snap.box > 0 -> "~ % sanvo --${snap.learnLang.code} --srs-lv${snap.box}"
                else -> "~ % sanvo --${snap.learnLang.code} --today"
            }
            views.setTextViewText(R.id.txt_cmd, cmdText)

            val wordPrefix = if (snap.theme == WidgetTheme.TERMINAL) "> " else ""
            views.setTextViewText(R.id.txt_word, "$wordPrefix${e.word}")
            views.setTextColor(R.id.txt_word, wordColor)

            val metaPrefix = if (snap.theme == WidgetTheme.TERMINAL) "# " else ""
            val metaText = if (e.phonetic.isBlank()) {
                "$metaPrefix${e.pos}  [${e.level}]"
            } else {
                "$metaPrefix${e.phonetic}  [${e.level}]"
            }
            views.setTextViewText(R.id.txt_meta, metaText)
            views.setTextColor(R.id.txt_meta, metaColor)

            val meaningPrefix = when (snap.theme) {
                WidgetTheme.TERMINAL -> "// "
                WidgetTheme.STICKY -> "= "
                else -> ""
            }
            views.setTextViewText(R.id.txt_meaning, "$meaningPrefix${e.meaning}")
            views.setTextColor(R.id.txt_meaning, accentColor)

            val exPrefix = if (snap.theme == WidgetTheme.TERMINAL) "// " else ""
            views.setTextViewText(R.id.txt_example, "$exPrefix${e.example}")
            views.setTextColor(R.id.txt_example, exampleColor)

            if (e.exampleTranslation.isNotBlank()) {
                views.setViewVisibility(R.id.txt_example_tr, View.VISIBLE)
                views.setTextViewText(R.id.txt_example_tr, "$exPrefix\u21B3 ${e.exampleTranslation}")
                views.setTextColor(R.id.txt_example_tr, trColor)
            } else {
                views.setViewVisibility(R.id.txt_example_tr, View.GONE)
            }

            // Render curated visual badge bitmap
            views.setImageViewBitmap(R.id.img_visual, VisualBadgeRenderer.renderBadge(e.visual, 144))

            // Style secondary pills
            for (btnId in listOf(R.id.btn_next, R.id.btn_quiz, R.id.btn_menu)) {
                views.setInt(btnId, "setBackgroundResource", secPillBg)
                views.setTextColor(btnId, secPillText)
            }

            // Silent broadcast button: Mark Known
            val knownIntent = Intent(context, SanvoWidgetProvider::class.java).apply {
                action = ACTION_MARK_KNOWN
                putExtra(EXTRA_CONCEPT_ID, e.conceptId)
            }
            val knownPending = PendingIntent.getBroadcast(
                context,
                1001 + appWidgetId,
                knownIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_known, knownPending)

            // Silent broadcast button: Next Word
            val nextIntent = Intent(context, SanvoWidgetProvider::class.java).apply {
                action = ACTION_NEXT_WORD
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                2001 + appWidgetId,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_next, nextPending)

            // Deep link: Quiz
            val quizIntent = Intent(Intent.ACTION_VIEW, Uri.parse("sanvo://quiz"), context, MainActivity::class.java)
            val quizPending = PendingIntent.getActivity(
                context,
                3001 + appWidgetId,
                quizIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_quiz, quizPending)

            // Deep link: Settings/Menu
            val menuIntent = Intent(Intent.ACTION_VIEW, Uri.parse("sanvo://settings"), context, MainActivity::class.java)
            val menuPending = PendingIntent.getActivity(
                context,
                4001 + appWidgetId,
                menuIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_menu, menuPending)

            // Tapping the main word opens app dashboard
            val homeIntent = Intent(context, MainActivity::class.java)
            val homePending = PendingIntent.getActivity(
                context,
                5001 + appWidgetId,
                homeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.txt_word, homePending)

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        SanvoWidgetProvider.refreshAll(applicationContext)
        return Result.success()
    }
}
