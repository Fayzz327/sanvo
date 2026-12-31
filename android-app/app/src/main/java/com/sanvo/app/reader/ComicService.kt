package com.sanvo.app.reader

import android.app.*
import android.content.*
import android.content.res.Configuration
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sanvo.app.data.AppLanguage
import com.sanvo.app.data.SpeechHelper
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognizer
import com.sanvo.app.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await

class ComicService : Service() {
    companion object {
        private const val STOP = "stop"
        private const val CHANNEL = "sanvo_reader"
        private const val NOTIFICATION = 7134
        internal val homeVisible = MutableStateFlow(false)
        internal var active by mutableStateOf<ComicLanguage?>(null)
            private set
        internal var automatic by mutableStateOf(false)
            private set
        internal var paused by mutableStateOf(false)
            private set

        internal fun startIntent(context: Context, grant: Intent, language: ComicLanguage, auto: Boolean) =
            Intent(context, ComicService::class.java)
                .putExtra("grant", grant).putExtra("language", language.code).putExtra("auto", auto)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var capture: TapCapture? = null
    private var overlay: ReaderOverlay? = null
    private var recognizer: TextRecognizer? = null
    private var translator: ComicTranslator? = null
    private val speaker = lazy { SpeechHelper(this) }
    private var reading: Job? = null
    private var captions: LiveCaptions? = null
    private var visible = true
    private var warnedAboutBlankFrame = false
    private val cache = object : LinkedHashMap<String, Dialogue>(80, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Dialogue>?) = size > 80
    }
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { stopSelf() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @Suppress("DEPRECATION")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (capture != null) return START_NOT_STICKY
        try {
            val language = ComicLanguage.entries.first { it.code == intent.getStringExtra("language") }
            val grant = checkNotNull(intent.getParcelableExtra<Intent>("grant"))
            check(Settings.canDrawOverlays(this))
            automatic = intent.getBooleanExtra("auto", false)
            paused = false
            val notification = notification(language)
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            } else {
                startForeground(NOTIFICATION, notification)
            }
            val manager = getSystemService(MediaProjectionManager::class.java)
            val projection = checkNotNull(manager.getMediaProjection(Activity.RESULT_OK, grant))
            capture = TapCapture(projection, resources.displayMetrics.densityDpi,
                onVisibility = { shown ->
                    if (visible != shown) {
                        visible = shown
                        refreshLive()
                    }
                },
                onResize = { refreshLive() },
                onStop = { stopSelf() })
            val size = displaySize()
            capture?.start(size.widthPixels, size.heightPixels)
            ContextCompat.registerReceiver(this, screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_NOT_EXPORTED)
            recognizer = language.recognizer()
            translator = ComicTranslator(language)
            overlay = ReaderOverlay(this, language, {
                if (automatic) togglePause() else read(language)
            }, { stopSelf() }) { text ->
                speaker.value.speak(text, AppLanguage.EN)
            }
            active = language
            if (automatic) {
                captions = LiveCaptions(this)
                overlay?.setLiveState(false)
            }
            overlay?.showMascot()
            if (automatic) scope.launch { homeVisible.collect { refreshLive() } }
            else Toast.makeText(this, "Ketuk Savi untuk menerjemahkan. Tahan untuk berhenti.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Savi belum bisa tampil. Periksa izin dan mulai lagi.", Toast.LENGTH_LONG).show()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun notification(language: ComicLanguage): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Penerjemah komik", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(this, 0, Intent(this, ComicService::class.java).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_reader_status)
            .setContentTitle("Savi aktif  ·  ${language.route}")
            .setContentText(when {
                paused -> "Dijeda. Ketuk Savi untuk melanjutkan."
                automatic -> "Menerjemahkan layar otomatis. Ketuk Savi untuk jeda."
                else -> "Ketuk Savi untuk menerjemahkan dengan Google."
            })
            .setOngoing(true)
            .addAction(R.drawable.ic_reader_status, "Hentikan sesi", stop)
            .build()
    }

    private fun togglePause() {
        val language = active ?: return
        paused = !paused
        overlay?.setLiveState(paused)
        refreshLive()
        runCatching { getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification(language)) }
        val text = if (paused) "Dijeda. Ketuk Savi untuk lanjut." else "Terjemahan otomatis aktif."
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    private fun refreshLive() {
        val layer = captions ?: return
        val session = capture ?: return
        val language = active ?: return
        val ocr = recognizer ?: return
        val model = translator ?: return
        reading?.cancel()
        layer.clear()
        session.pause()
        cache.clear()
        if (!visible || paused || homeVisible.value) return
        try {
            session.follow(moved = { dy ->
                reading?.cancel()
                layer.shift(dy)
            }, blank = {
                if (!warnedAboutBlankFrame) {
                    warnedAboutBlankFrame = true
                    Toast.makeText(this, "Layar terbaca hitam. Halaman mungkin dilindungi. Coba gambar lain yang bisa dibagikan.", Toast.LENGTH_LONG).show()
                }
            }, settled = { bitmap ->
                reading?.cancel()
                reading = scope.launch {
                    try {
                        val page = readPage(bitmap, ocr, language.code)
                        ensureActive()
                        val results = mutableListOf<Subtitle>()
                        for (bubble in page.bubbles) {
                            val dialogue = cache[bubble.text] ?: model.read(bubble.text).also {
                                ensureActive()
                                cache[bubble.text] = it
                            }
                            results.add(Subtitle(bubble, dialogue))
                        }
                        ensureActive()
                        layer.render(page.width, page.height, page.lines, results, overlay?.mascotBounds())
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        layer.clear()
                        stopSelf()
                        Toast.makeText(this@ComicService, "Savi berhenti. Periksa izin dan siapkan ulang bahasa.", Toast.LENGTH_LONG).show()
                    }
                }
            })
        } catch (_: Exception) { stopSelf() }
    }

    private fun read(language: ComicLanguage) {
        if (reading?.isActive == true) return
        val ui = overlay ?: return
        val session = capture ?: return
        val ocr = recognizer ?: return
        val model = translator ?: return
        reading = scope.launch {
            try {
                check(Settings.canDrawOverlays(this@ComicService))
                ui.hide()
                delay(180) // Let the compositor remove Savi and the previous result.
                val bitmap = session.frame()
                ui.busy()
                val task = ocr.process(InputImage.fromBitmap(bitmap, 0))
                task.addOnCompleteListener { bitmap.recycle() }
                val blocks = task.await().textBlocks.map {
                    ComicBlock(it.text, it.boundingBox?.top ?: 0, it.boundingBox?.left ?: 0)
                }
                val lines = dialogueBlocks(blocks, language.code)
                if (lines.isEmpty()) {
                    ui.message("Teks belum terbaca. Perbesar balon dialog dan periksa bahasa. Aplikasi yang melindungi layar bisa menghasilkan gambar kosong.")
                    return@launch
                }
                val results = lines.take(MAX_BLOCKS).map { source -> model.read(source) }
                ui.showResults(results, lines.size > MAX_BLOCKS)
            } catch (_: TimeoutCancellationException) {
                ui.message("Layar belum terlihat. Buka kembali aplikasi yang dibagikan lalu coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (Settings.canDrawOverlays(this@ComicService)) {
                    ui.message("Gagal membaca halaman. Coba lagi atau hentikan sesi dan siapkan ulang bahasa di Sanvo.")
                } else stopSelf()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun displaySize() = DisplayMetrics().also {
        getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(it)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (Build.VERSION.SDK_INT < 34) {
            val size = displaySize()
            capture?.resize(size.widthPixels, size.heightPixels)
        }
        overlay?.onRotate()
    }

    override fun onDestroy() {
        active = null
        automatic = false
        paused = false
        scope.cancel()
        captions?.clear()
        captions = null
        cache.clear()
        runCatching { unregisterReceiver(screenOff) }
        overlay?.close()
        runCatching { capture?.close() }
        recognizer?.close()
        translator?.close()
        if (speaker.isInitialized()) speaker.value.shutdown()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
