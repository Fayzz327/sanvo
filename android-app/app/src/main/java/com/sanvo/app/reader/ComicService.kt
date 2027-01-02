package com.sanvo.app.reader

import android.app.*
import android.content.*
import android.content.res.Configuration
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjectionManager
import android.media.projection.MediaProjection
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
import com.google.mlkit.vision.text.TextRecognizer
import com.sanvo.app.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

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

        internal fun startIntent(context: Context, grant: Intent, language: ComicLanguage, auto: Boolean,
                                 mode: ReaderMode, focus: Boolean, crop: Boolean, top: Boolean) =
            Intent(context, ComicService::class.java)
                .putExtra("grant", grant).putExtra("language", language.code).putExtra("auto", auto)
                .putExtra("mode", mode.name).putExtra("focus", focus)
                .putExtra("crop", crop).putExtra("top", top)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var capture: TapCapture? = null
    private var overlay: ReaderOverlay? = null
    private var recognizer: TextRecognizer? = null
    private var translator: ComicTranslator? = null
    private val speaker = lazy { SpeechHelper(this) }
    private var reading: Job? = null
    private var captions: LiveCaptions? = null
    private var mode = ReaderMode.COMIC
    private var area = ReadingArea.full
    private var focus = true
    private var top = false
    private var editing = false
    private var chooseFirst = false
    private var latest = emptyList<Dialogue>()
    private var limited = false
    private var movieJob: Job? = null
    private var expire: Job? = null
    private var projection: MediaProjection? = null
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
            mode = ReaderMode.valueOf(intent.getStringExtra("mode") ?: ReaderMode.COMIC.name)
            automatic = mode != ReaderMode.COMIC || intent.getBooleanExtra("auto", false)
            area = if (mode == ReaderMode.SUBTITLE) ReadingArea.subtitles else ReadingArea.full
            focus = intent.getBooleanExtra("focus", true)
            top = intent.getBooleanExtra("top", false)
            chooseFirst = mode == ReaderMode.SUBTITLE ||
                (mode == ReaderMode.COMIC && intent.getBooleanExtra("crop", false))
            paused = false
            val notification = notification(language)
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            } else {
                startForeground(NOTIFICATION, notification)
            }
            val manager = getSystemService(MediaProjectionManager::class.java)
            val projection = checkNotNull(manager.getMediaProjection(Activity.RESULT_OK, grant))
            this.projection = projection
            capture = TapCapture(projection, resources.displayMetrics.densityDpi,
                onVisibility = { shown ->
                    if (visible != shown) {
                        visible = shown
                        refreshLive()
                    }
                },
                onResize = { if (editing) chooseArea() else refreshLive() },
                onStop = { stopSelf() })
            val size = displaySize()
            capture?.start(size.widthPixels, size.heightPixels, mode == ReaderMode.SPEECH)
            ContextCompat.registerReceiver(this, screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_NOT_EXPORTED)
            if (mode != ReaderMode.SPEECH) recognizer = language.recognizer()
            translator = ComicTranslator(language)
            overlay = ReaderOverlay(this, language, {
                if (chooseFirst) chooseArea() else if (automatic) togglePause() else read(language)
            }, { stopSelf() }, if (mode == ReaderMode.SPEECH) null else ::chooseArea) { text ->
                speaker.value.speak(text, AppLanguage.EN)
            }
            active = language
            if (automatic) {
                captions = LiveCaptions(this)
                overlay?.setLiveState(false)
            }
            overlay?.showMascot()
            if (automatic) scope.launch { homeVisible.collect { refreshLive() } }
            if (chooseFirst) Toast.makeText(this, "Buka halaman, lalu ketuk Savi untuk memilih area.", Toast.LENGTH_LONG).show()
            else if (!automatic) Toast.makeText(this, "Ketuk Savi untuk menerjemahkan. Tahan untuk berhenti.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Savi belum bisa tampil. Periksa izin dan mulai lagi.", Toast.LENGTH_LONG).show()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun notification(language: ComicLanguage): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Penerjemah Savi", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(this, 0, Intent(this, ComicService::class.java).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_reader_status)
            .setContentTitle("Savi aktif  ·  ${language.route}")
            .setContentText(when {
                paused -> "Dijeda. Tekan Lanjut untuk membaca lagi."
                mode == ReaderMode.SPEECH -> "Mendengarkan audio media. Ketuk Savi untuk jeda."
                mode == ReaderMode.SUBTITLE -> "Membaca subtitle Inggris. Ketuk Savi untuk jeda."
                automatic -> "Menerjemahkan layar otomatis. Ketuk Savi untuk jeda."
                else -> "Ketuk Savi untuk menerjemahkan dengan Google."
            })
            .setOngoing(true)
            .addAction(R.drawable.ic_reader_status, "Hentikan sesi", stop)
            .build()
    }

    private fun chooseArea() {
        val session = capture ?: return
        editing = true
        chooseFirst = false
        reading?.cancel()
        session.pause()
        refreshLive()
        overlay?.selectArea(session.width, session.height, area) { selected ->
            area = selected
            editing = false
            paused = false
            latest = emptyList()
            if (automatic) overlay?.setLiveState(false)
            overlay?.showMascot()
            refreshLive()
            updateNotification()
        }
    }

    private fun updateNotification() {
        val language = active ?: return
        runCatching { getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification(language)) }
    }

    private fun togglePause() {
        if (active == null) return
        paused = !paused
        overlay?.setLiveState(paused)
        refreshLive()
        if (paused) overlay?.pausedResults(latest, limited) else overlay?.showMascot()
        updateNotification()
    }

    private fun refreshLive() {
        val layer = captions ?: return
        val session = capture ?: return
        val language = active ?: return
        val model = translator ?: return
        movieJob?.cancel()
        expire?.cancel()
        reading?.cancel()
        layer.clear()
        overlay?.hideBlankHint()
        session.pause()
        cache.clear()
        if (!visible || paused || homeVisible.value || editing || chooseFirst) return
        latest = emptyList()
        limited = false
        if (mode != ReaderMode.COMIC) {
            startMovie(session)
            return
        }
        val ocr = recognizer ?: return
        try {
            session.follow(area, moved = { dy ->
                reading?.cancel()
                if (dy == null) latest = emptyList()
                overlay?.hideBlankHint()
                layer.shift(dy)
            }, blank = {
                if (!warnedAboutBlankFrame) {
                    warnedAboutBlankFrame = true
                    overlay?.showBlankHint()
                }
            }, settled = { bitmap ->
                reading?.cancel()
                reading = scope.launch {
                    try {
                        val page = readPage(bitmap, ocr, language.code, area, focus)
                        ensureActive()
                        val results = mutableListOf<Subtitle>()
                        limited = page.bubbles.size > MAX_BLOCKS
                        for (bubble in page.bubbles.take(MAX_BLOCKS)) {
                            val dialogue = cache[bubble.text] ?: model.read(bubble.text).also {
                                ensureActive()
                                cache[bubble.text] = it
                            }
                            results.add(Subtitle(bubble, dialogue))
                        }
                        ensureActive()
                        latest = results.map { it.dialogue }
                        layer.render(page.width, page.height, page.lines, results, overlay?.mascotBounds(), area)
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

    private fun startMovie(session: TapCapture) {
        val grant = projection ?: return
        val layer = captions ?: return
        val model = translator ?: return
        val spoken = mode == ReaderMode.SPEECH
        var translation: Job? = null
        var lastSource = ""
        var misses = 0
        fun clearLine() {
            translation?.cancel()
            lastSource = ""
            latest = emptyList()
            layer.clear()
        }
        fun line(text: String) {
            val source = text.trim()
            if (source.isEmpty()) {
                if (++misses >= 2) clearLine()
                return
            }
            misses = 0
            expire?.cancel()
            expire = scope.launch {
                delay(if (spoken) 4200 else 2600)
                clearLine()
            }
            if (lastSource == source) return
            lastSource = source
            translation?.cancel()
            if (!spoken) layer.clear()
            translation = scope.launch {
                try {
                    val dialogue = cache[source] ?: model.read(source).also {
                        ensureActive()
                        cache[source] = it
                    }
                    ensureActive()
                    latest = listOf(dialogue)
                    // With burned-in subtitles the existing English line stays in place.
                    val card = if (spoken) dialogue.copy(original = source) else dialogue
                    layer.movie(card, if (spoken) null else area, session.width, session.height,
                        top, overlay?.mascotBounds())
                } catch (cancel: CancellationException) { throw cancel }
                catch (_: Exception) { clearLine() }
            }
        }
        val job = scope.launch {
            try {
                if (spoken && Build.VERSION.SDK_INT >= 29) {
                    MovieSpeech.listen(this@ComicService, grant, ::line) {
                        Toast.makeText(this@ComicService, "Audio tidak terdengar. Pemutar mungkin memblokir berbagi suara.",
                            Toast.LENGTH_LONG).show()
                    }
                } else if (!spoken) {
                    val ocr = checkNotNull(recognizer)
                    session.watchSubtitles(area, { reading?.isActive != true }) { image ->
                        reading = scope.launch {
                            try {
                                val page = readPage(image, ocr, "en", video = true)
                                ensureActive()
                                line(subtitleText(page.bubbles, page.width))
                            } catch (cancel: CancellationException) { throw cancel }
                            catch (_: Exception) { line("") }
                        }
                    }
                    awaitCancellation()
                }
            } catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) {
                Toast.makeText(this@ComicService, "Sesi video berhenti. Periksa izin dan siapkan ulang bahasa.",
                    Toast.LENGTH_LONG).show()
                stopSelf()
            } finally {
                translation?.cancel()
            }
        }
        movieJob = job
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
                val lines = readPage(bitmap, ocr, language.code, area, focus).bubbles.map { it.text }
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
        projection = null
        latest = emptyList()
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
